package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.runSkikoComposeUiTest

import com.budgetbuddy.api.AccessTokenDto
import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.CategoryComparisonDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.CategorySpendingDto
import com.budgetbuddy.api.EvolutionMonthDto
import com.budgetbuddy.api.FinancialOverviewDto
import com.budgetbuddy.api.FinancialOverviewResponse
import com.budgetbuddy.api.ForecastDto
import com.budgetbuddy.api.ForecastResponse
import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.IssuedTokenDto
import com.budgetbuddy.api.LotDto
import com.budgetbuddy.api.McpCallDto
import com.budgetbuddy.api.MonthAmountsDto
import com.budgetbuddy.api.MonthBalanceDto
import com.budgetbuddy.api.MonthComparisonDto
import com.budgetbuddy.api.MonthlySummaryDto
import com.budgetbuddy.api.OrderDto
import com.budgetbuddy.api.PendingDto
import com.budgetbuddy.api.PeriodAmountsDto
import com.budgetbuddy.api.PeriodReportDto
import com.budgetbuddy.api.PeriodSpendingDto
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.api.PortfolioPointDto
import com.budgetbuddy.api.PriceDto
import com.budgetbuddy.api.ProposalDetailDto
import com.budgetbuddy.api.ProposalDto
import com.budgetbuddy.api.RecurrenceDto
import com.budgetbuddy.api.SaleDto
import com.budgetbuddy.api.SavingsGoalDto
import com.budgetbuddy.api.SoldLotDto
import com.budgetbuddy.api.SpendingReviewDto
import com.budgetbuddy.api.SpendingToReviewDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.api.WorthPointDto

/** In the window of a laptop and with a lot of data, only the lists inside a panel move: no page and no dialog. */
@OptIn(ExperimentalTestApi::class)
class StillScreensTest {
    private val categories =
        List(14) { CategoryDto("c$it", "Categoría $it", if (it < 11) "expense" else "income", "#1F5AA6", it) }
    private val accounts =
        List(9) { AccountDto("a$it", "Cuenta $it", if (it == 0) "investment" else "bank", 123_450) }

    private fun transaction(
        id: Int,
        status: String,
    ) = TransactionDto(
        "t$id",
        "a1",
        "Cuenta 1",
        categories[id % 11],
        70_000,
        "2026-12-${(id % 20 + 1).toString().padStart(2, '0')}",
        "Movimiento $id",
        "expense",
        status = status,
        origin = "recurring",
    )

    private val funds =
        List(8) { fund ->
            FundDto(
                "f$fund",
                "Fondo $fund",
                "IE000ZYRH0Q7",
                "a0",
                "10.8206",
                17_248,
                17_446,
                "16.123",
                "2026-12-22",
                List(12) { LotDto("2025-${(it + 1).toString().padStart(2, '0')}-03", "10.8", "15.94", 17_248, 17_446) },
                List(12) { OrderDto("o$fund-$it", "buy", "2026-12-03", 30_000, "18.8206", "15.94") },
                List(6) {
                    SaleDto("s$fund-$it", "2026-12-08", "2026-12-10", listOf(SoldLotDto("2026-12-01", "8", 12_752, 9)))
                },
            )
        }

    private fun server(location: String): FakeServer {
        val months = List(12) { "2026-${(it + 1).toString().padStart(2, '0')}" }
        val server =
            FakeServer(
                location,
                "GET /api/accounts" to { json(accounts + accounts.map { it.copy(id = "x${it.id}", archived = true) }) },
                "GET /api/categories" to { json(categories) },
                "GET /api/transactions" to
                    {
                        json(
                            TransactionPageDto(
                                List(25) {
                                    transaction(
                                        it,
                                        if (it ==
                                            1
                                        ) {
                                            "paid"
                                        } else {
                                            "pending"
                                        },
                                    )
                                },
                                90,
                                0,
                                0,
                            ),
                        )
                    },
                "GET /api/budgets" to
                    { json(categories.take(11).map { BudgetDto(it, 60_000, 70_000, 116, "exceeded") }) },
                "GET /api/recurrences" to
                    {
                        json(
                            List(15) {
                                RecurrenceDto(
                                    "r$it",
                                    "a1",
                                    "c1",
                                    "expense",
                                    70_000,
                                    "Recibo $it",
                                    "monthly",
                                    "2026-01-05",
                                    null,
                                    "2027-01-05",
                                )
                            },
                        )
                    },
                "GET /api/reports/summary" to
                    {
                        json(
                            MonthlySummaryDto(
                                MonthAmountsDto("2026-12", 200_000, 134_000),
                                MonthAmountsDto("2026-11", 160_000, 90_000),
                                PendingDto(0, 70_000, 1),
                                categories.take(11).map { CategorySpendingDto(it, 9_000) },
                            ),
                        )
                    },
                "GET /api/reports/comparison" to
                    {
                        json(
                            MonthComparisonDto(
                                months.slice(8..10),
                                categories.take(11).map { CategoryComparisonDto(it, 9_000, 8_000, listOf(1, 2, 3)) },
                            ),
                        )
                    },
                "GET /api/reports/evolution" to
                    { json(months.map { EvolutionMonthDto(it, 100, 50, 50, 123_450, 40_000, 39_000) }) },
                "GET /api/reports/period" to
                    {
                        json(
                            PeriodReportDto(
                                "2026-01-01",
                                "2026-12-23",
                                PeriodAmountsDto(2_000_000, 1_340_000),
                                PeriodAmountsDto(1_600_000, 900_000),
                                categories.take(11).map { PeriodSpendingDto(it, 99_000, 80_000) },
                                months.map { MonthAmountsDto(it, 200_000, 134_000) },
                                months.mapIndexed { index, month ->
                                    WorthPointDto("$month-20", 100_000L + index * index * 900, 40_000, 39_000)
                                },
                            ),
                        )
                    },
                "GET /api/reports/forecast" to
                    {
                        val past = months.slice(8..10).map { MonthBalanceDto(it, 90_000) }
                        json(ForecastResponse(ForecastDto(past, 123_450, 10_000, "2027-12", 240_049)))
                    },
                "GET /api/funds" to
                    { json(PortfolioDto(funds, months.map { PortfolioPointDto("$it-28", 17_446, 17_248) })) },
                "GET /api/funds/f1/prices" to { json(List(40) { PriceDto("2026-12-22", "16.123") }) },
                "GET /api/goals" to
                    {
                        json(
                            List(9) {
                                SavingsGoalDto(
                                    "g$it",
                                    "Objetivo $it",
                                    90_000,
                                    "2027-05-01",
                                    100,
                                    1,
                                    100,
                                    "saving",
                                )
                            },
                        )
                    },
                "GET /api/reports/to-review" to
                    {
                        val item =
                            SpendingToReviewDto("repeated", "Cuota", categories[1], 1_299, null, 9, "2026-12-05", 1)
                        json(SpendingReviewDto(List(20) { item }, 1_299))
                    },
                "GET /api/me/proposals" to
                    {
                        json(
                            List(5) {
                                ProposalDto(
                                    "p$it",
                                    "Claude",
                                    "categorize_transactions",
                                    "2026-12-23T10:15:00Z",
                                    listOf(ProposalDetailDto("category", "Casa")),
                                    List(9) { id -> transaction(id, "paid") },
                                )
                            },
                        )
                    },
                "GET /api/reports/overview" to
                    {
                        val month = MonthAmountsDto("2026-08", 0, 0)
                        val overview =
                            FinancialOverviewDto(
                                "2026-01",
                                "2026-11",
                                210_000,
                                160_000,
                                1,
                                1,
                                1,
                                30,
                                month,
                                emptyList(),
                            )
                        json(FinancialOverviewResponse(overview))
                    },
                "GET /api/rules" to { "[]" },
                "GET /api/me/tokens" to {
                    json(
                        List(12) { AccessTokenDto("k$it", "Token $it", "read", "2026-12-01", "2027-05-30") },
                    )
                },
                "GET /api/me/mcp-calls" to
                    { json(List(20) { McpCallDto("Token", "get_forecast", "2026-12-23T10:15:00Z", null) }) },
                "POST /api/me/tokens" to { json(IssuedTokenDto("new", "bb_" + "s".repeat(60))) },
            )
        server.platform.installation = FakeInstallation()
        return server
    }

    /** What the window of this laptop shows: 1920 × 1080 at 150 %, without the title and the task bar. */
    private fun onLaptop(test: suspend ComposeUiTest.() -> Unit) =
        runSkikoComposeUiTest(Size(1280f, 650f), block = test)

    /** How far each element with [tag] can move. */
    private fun ComposeUiTest.travel(tag: String): List<Float> {
        waitForIdle()
        return onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().map {
            it.config
                .getOrNull(SemanticsProperties.VerticalScrollAxisRange)
                ?.maxValue
                ?.invoke() ?: 0f
        }
    }

    private fun page(
        location: String,
        ready: String,
        vararg tabs: String,
    ) = onLaptop {
        val server = server(location)
        setContent { App(server.platform) }
        waitForTag(ready)
        assertEquals(listOf(0f), travel("page"), location)
        tabs.forEach {
            click("tab-$it")
            waitForIdle()
            assertEquals(listOf(0f), travel("page"), "$location, $it")
        }
    }

    private fun dialog(
        location: String,
        vararg clicks: String,
        installed: Boolean = true,
    ) = onLaptop {
        val server = server(location)
        if (!installed) server.platform.installation = null
        setContent { App(server.platform) }
        clicks.forEach { click(it) }
        waitForTag("dialog-body")
        assertEquals(listOf(0f), travel("dialog-body"), "$location, ${clicks.last()}")
    }

    @Test
    fun `the dashboard stays still`() = page("/dashboard", "net-worth", "spending", "comparison", "history")

    @Test
    fun `the dashboard of a period stays still`() =
        page("/dashboard?period=twelve", "net-worth", "spending", "comparison", "history")

    @Test
    fun `the notices of the dashboard fit`() =
        onLaptop {
            setContent { App(server("/dashboard").platform) }
            waitForTag("all-alerts")
            assertEquals(listOf(0f), travel("notices"))
        }

    @Test
    fun `transactions stay still and only their list moves`() =
        onLaptop {
            setContent { App(server("/transactions").platform) }
            waitForTag("shown")
            assertEquals(listOf(0f), travel("page"))
            assertTrue(travel("scroll-area").single() > 0)
        }

    @Test
    fun `accounts stay still`() = page("/accounts", "net-worth")

    @Test
    fun `categories stay still`() = page("/categories", "edit-Categoría 1")

    @Test
    fun `recurring transactions stay still`() = page("/recurring", "confirm-all", "review")

    @Test
    fun `budgets stay still`() = page("/budgets", "budget-Categoría 1")

    @Test
    fun `goals stay still`() = page("/goals", "goal-Objetivo 1")

    @Test
    fun `investments stay still`() = page("/investments", "funds-value", "funds")

    @Test
    fun `a fund stays still`() = page("/investments?fund=f1", "figure-Valor", "prices")

    @Test
    fun `sales stay still`() = page("/investments?sales=2026", "sales-gain")

    @Test
    fun `the import stays still`() = page("/import", "choose-file")

    @Test
    fun `the password of the backups fits`() = dialog("/profile", "tab-backups", "encrypt-backups")

    @Test
    fun `the profile stays still`() = page("/profile", "profile-save", "about", "password", "assistants", "backups")

    @Test
    fun `the way in stays still`() =
        onLaptop {
            val server = server("/login")
            server.platform.storage.clear()
            setContent { App(server.platform) }
            waitForTag("submit")
            assertEquals(listOf(0f), travel("page"))
            server.platform.goTo("/register")
            waitForTag("currency")
            assertEquals(listOf(0f), travel("page"))
        }

    @Test
    fun `the forms of what is recorded fit`() {
        dialog("/transactions", "new-transaction")
        dialog("/transactions", "new-transaction", "add-part")
        dialog("/transactions", "edit-Movimiento 0")
        dialog("/transactions", "edit-Movimiento 1", "kind-transfer")
        dialog("/recurring", "new-recurrence")
        dialog("/recurring", "edit-Recibo 1")
        dialog("/investments", "new-order")
        dialog("/investments", "tab-funds", "order-o0-1")
        dialog("/investments", "tab-funds", "new-fund")
        dialog("/investments?fund=f1", "tab-prices", "add-price")
    }

    @Test
    fun `the forms of what is planned and organized fit`() {
        dialog("/budgets", "new-budget")
        dialog("/goals", "new-goal")
        dialog("/goals", "edit-Objetivo 1")
        dialog("/accounts", "new-account")
        dialog("/accounts", "edit-Cuenta 1")
        dialog("/categories", "new-category")
        dialog("/categories", "edit-Categoría 1")
        dialog("/categories", "rules")
    }

    @Test
    fun `the token of an assistant fits`() {
        dialog("/profile", "tab-assistants", "new-token")
        dialog("/profile", "tab-assistants", "new-token", "token-assistant", "token-assistant-CODEX", "dialog-submit")
    }
}
