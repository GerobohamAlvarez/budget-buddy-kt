package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest

import com.budgetbuddy.api.AboutUserDto
import com.budgetbuddy.api.AccessTokenDto
import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.BudgetRequest
import com.budgetbuddy.api.CategoryComparisonDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.CategorySpendingDto
import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.EvolutionMonthDto
import com.budgetbuddy.api.FinancialOverviewDto
import com.budgetbuddy.api.FinancialOverviewResponse
import com.budgetbuddy.api.ForecastDto
import com.budgetbuddy.api.ForecastResponse
import com.budgetbuddy.api.ImportRequest
import com.budgetbuddy.api.ImportRowDto
import com.budgetbuddy.api.IssuedTokenDto
import com.budgetbuddy.api.McpCallDto
import com.budgetbuddy.api.MonthAmountsDto
import com.budgetbuddy.api.MonthBalanceDto
import com.budgetbuddy.api.MonthComparisonDto
import com.budgetbuddy.api.MonthlySummaryDto
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.PasswordRequest
import com.budgetbuddy.api.PendingDto
import com.budgetbuddy.api.PeriodAmountsDto
import com.budgetbuddy.api.PeriodReportDto
import com.budgetbuddy.api.PeriodSpendingDto
import com.budgetbuddy.api.ProposalDetailDto
import com.budgetbuddy.api.ProposalDto
import com.budgetbuddy.api.RecurrenceDto
import com.budgetbuddy.api.RecurrenceRequest
import com.budgetbuddy.api.RuleCategoryRequest
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.api.RuleMatchesDto
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.SavingsGoalDto
import com.budgetbuddy.api.SavingsGoalRequest
import com.budgetbuddy.api.SessionDto
import com.budgetbuddy.api.SpendingReviewDto
import com.budgetbuddy.api.SpendingToReviewDto
import com.budgetbuddy.api.StatementPreviewDto
import com.budgetbuddy.api.StatementRequest
import com.budgetbuddy.api.StatementRowDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.api.TransferRequest
import com.budgetbuddy.api.WorthPointDto
import com.budgetbuddy.frontend.i18n.plusMonths

@OptIn(ExperimentalTestApi::class)
class PlanningScreensTest {
    private val food = CategoryDto("food", "Comida", "expense", "#B54708", 2)
    private val home = CategoryDto("home", "Casa", "expense", "#1F5AA6")
    private val salary = CategoryDto("salary", "Salario", "income", "#1F5AA6")
    private val accounts =
        listOf(
            AccountDto("bank", "Banco", "bank", 123_450),
            AccountDto("cash", "Efectivo", "cash", 0),
            AccountDto("old", "Vieja", "bank", 0, archived = true),
        )
    private val rent =
        TransactionDto(
            "r1",
            "bank",
            "Banco",
            home,
            70_000,
            "2026-12-05",
            "Alquiler",
            "expense",
            status = "pending",
            origin = "recurring",
        )
    private var forecast: ForecastDto? =
        ForecastDto(
            listOf(
                MonthBalanceDto("2026-09", 90_000),
                MonthBalanceDto("2026-10", 100_000),
                MonthBalanceDto("2026-11", 110_000),
            ),
            123_450,
            10_000,
            "2027-12",
            240_049,
        )

    /** Two years: 24 months of 100 € in and 60 € out. */
    private val periodReport =
        PeriodReportDto(
            "2025-01-01",
            "2026-12-31",
            PeriodAmountsDto(240_000, 144_000),
            PeriodAmountsDto(120_000, 0),
            listOf(PeriodSpendingDto(food, 144_000, 100_000), PeriodSpendingDto(home, 0, 20_000)),
            List(24) { MonthAmountsDto(plusMonths("2025-01", it), 10_000, 6_000) },
            listOf(WorthPointDto("2024-12-31", 100_000), WorthPointDto("2026-12-23", 196_000, 50_000, 48_000)),
        )

    private fun server(
        location: String,
        vararg more: Pair<String, () -> String>,
    ) = FakeServer(
        location,
        "GET /api/accounts" to { json(accounts) },
        "GET /api/categories" to { json(listOf(food, home, salary)) },
        "GET /api/transactions" to { json(TransactionPageDto(listOf(rent), 1, 0, 0)) },
        "GET /api/budgets" to {
            json(
                listOf(
                    BudgetDto(food, 50_000, 43_687, 87, "warning"),
                    BudgetDto(home, 60_000, 70_000, 116, "exceeded"),
                ),
            )
        },
        "GET /api/reports/summary" to {
            json(
                MonthlySummaryDto(
                    MonthAmountsDto("2026-12", 200_000, 134_000),
                    MonthAmountsDto("2026-11", 160_000, 0),
                    PendingDto(0, 70_000, 1),
                    listOf(CategorySpendingDto(home, 90_313), CategorySpendingDto(food, 43_687)),
                ),
            )
        },
        "GET /api/reports/comparison" to {
            json(
                MonthComparisonDto(
                    listOf("2026-09", "2026-10", "2026-11"),
                    listOf(
                        CategoryComparisonDto(food, 43_687, 35_687, listOf(30_000, 40_000, 37_061)),
                        CategoryComparisonDto(home, 0, 70_000, listOf(70_000, 70_000, 70_000)),
                    ),
                ),
            )
        },
        "GET /api/reports/evolution" to {
            json(
                List(
                    12,
                ) {
                    EvolutionMonthDto(
                        "2026-${(it + 1).toString().padStart(2, '0')}",
                        100,
                        50,
                        50L * (it + 1),
                        123_450,
                    )
                },
            )
        },
        "GET /api/reports/forecast" to { json(ForecastResponse(forecast)) },
        "GET /api/reports/period" to { json(periodReport) },
        *more,
    )

    private inline fun <reified T> FakeServer.body(route: String): T =
        ApiJson.decodeFromString(sent(route).single().body)

    private fun ComposeUiTest.text(
        tag: String,
        expected: String,
    ) {
        waitForTag(tag)
        onNodeWithTag(tag).assertTextEquals(expected)
    }

    @Test
    fun `the dashboard shows the month, warns and changes of month`() =
        onComputer {
            val server = server("/dashboard")
            setContent { App(server.platform) }
            text("summary-income", "2.000,00 €")
            text("summary-balance", "660,00 €")
            text("net-worth", "1.234,50 €")
            text("month-change", "+660,00 € en el mes")
            waitForText("Casa se ha pasado en 100,00\u00A0€")
            waitForText("Comida va por el 87\u00A0%")
            waitForText("+25 % frente a noviembre")
            waitForText("Sin datos de noviembre")
            waitForText("Ahorras el 33 % de lo que ingresas")
            click("tab-comparison")
            waitForText("La media es la de los 3 meses anteriores.")
            text("difference-Comida", "+80,00 €")
            text("difference-Casa", "−700,00 €")
            click("tab-history")
            text("evolution-saved", "+6,00 €")
            click("tab-general")
            click("range-FORECAST")
            val end = hasContentDescription(", Diciembre 2027 ", substring = true)
            waitUntil(timeoutMillis = PATIENCE) { onAllNodes(end).fetchSemanticsNodes().size == 1 }
            click("period-previous")
            waitUntil(timeoutMillis = PATIENCE) {
                "month=2026-11" in
                    server.sent("GET /api/reports/summary").last().query
            }
            onNodeWithTag("period").assertContentDescriptionEquals("Elegir periodo: Noviembre 2026")
        }

    @Test
    fun `with more pending and alerts than fit the dashboard leads to the rest`() =
        onComputer {
            val many = List(5) { rent.copy(id = "r$it", description = "Recibo $it", date = "2026-12-0${9 - it}") }
            val over =
                List(5) { BudgetDto(food.copy(id = "c$it", name = "Gasto $it"), 100, 200L + it, 200 + it, "exceeded") }
            val server =
                server(
                    "/dashboard",
                    "GET /api/transactions" to { json(TransactionPageDto(many, 5, 0, 0)) },
                    "GET /api/budgets" to { json(over) },
                    "GET /api/recurrences" to { "[]" },
                    *Array(5) { "POST /api/transactions/r$it/pay" to { "" } },
                )
            setContent { App(server.platform) }
            // First those that have waited longest, and the budgets furthest over.
            waitForTag("pay-Recibo 4")
            onNodeWithTag("pay-Recibo 3").assertDoesNotExist()
            onNodeWithTag("alert-Gasto 4").assertExists()
            onNodeWithTag("alert-Gasto 1").assertDoesNotExist()
            onNodeWithTag("all-alerts").assertExists()
            click("all-pending")
            click("confirm-all")
            waitForText("Se confirmarán 5 transacciones por un total de −3.500,00 €.")
            server.failures["POST /api/transactions/r2/pay"] = "conflict"
            click("dialog-submit")
            waitForText("Se confirmarán 3 transacciones por un total de −2.100,00 €.")
            server.failures.clear()
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/recurrences").size == 2 }
            assertEquals(1, server.sent("POST /api/transactions/r4/pay").size)
            assertEquals(1, server.sent("POST /api/transactions/r0/pay").size)
        }

    @Test
    fun `with funds the net worth says what is in them`() =
        onComputer {
            val months =
                listOf(
                    EvolutionMonthDto("2026-11", 0, 0, 0, 100_000, 40_000, 39_000),
                    EvolutionMonthDto("2026-12", 0, 0, 0, 123_450, 50_000, 48_000),
                )
            setContent { App(server("/dashboard", "GET /api/reports/evolution" to { json(months) }).platform) }
            text("net-worth", "1.234,50 €")
            text("month-change", "+234,50 € en el mes")
            text("in-accounts", "734,50 €")
            text("in-funds", "500,00 €")
            text("unsold-gain", "+20,00 €")
        }

    @Test
    fun `without history there is no forecast`() =
        onComputer {
            forecast = null
            setContent { App(server("/dashboard", "GET /api/budgets" to { "[]" }).platform) }
            waitForTag("no-forecast")
        }

    @Test
    fun `the forecast says what there will be at the end of the year`() =
        onComputer {
            setContent { App(server("/dashboard", "GET /api/budgets" to { "[]" }).platform) }
            text("forecast", "unos 2.400 €")
            waitForText("Si sigues ahorrando unos 100 € al mes. Es una estimación.")
        }

    @Test
    fun `a pending transaction is confirmed or skipped`() =
        onComputer {
            val server =
                server(
                    "/recurring",
                    "GET /api/recurrences" to { "[]" },
                    "POST /api/transactions/r1/pay" to { "" },
                    "POST /api/transactions/r1/skip" to { "" },
                    "POST /api/transactions/r1/reopen" to { "" },
                )
            setContent { App(server.platform) }
            click("pay-Alquiler")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/recurrences").size == 2 }
            click("skip-Alquiler")
            waitForText("Alquiler saltada esta vez")
            assertEquals(1, server.sent("POST /api/transactions/r1/skip").size)
            click("pay-Alquiler")
            waitForText("Alquiler confirmada")
            click("undo")
            waitForText("Deshecho")
            assertEquals(1, server.sent("POST /api/transactions/r1/reopen").size)
        }

    @Test
    fun `schedules and stops a recurring transaction`() =
        onComputer {
            val gym =
                RecurrenceDto(
                    "g",
                    "bank",
                    "food",
                    "expense",
                    3_000,
                    "Gimnasio",
                    "weekly",
                    "2026-12-21",
                    null,
                    "2026-12-28",
                )
            val server =
                server(
                    "/recurring",
                    "GET /api/recurrences" to { json(listOf(gym)) },
                    "POST /api/recurrences" to { json(CreatedDto("new")) },
                    "DELETE /api/recurrences/g" to { "" },
                )
            setContent { App(server.platform) }
            waitForText("Comida · Cada semana, el lunes · Próxima: 28 de diciembre")
            click("new-recurrence")
            click("dialog-submit")
            waitForTag("description-error")
            click("kind-income")
            choose("category", "salary")
            onNodeWithTag("description").performTextInput("Nómina")
            onNodeWithTag("amount").performTextInput("1850")
            choose("frequency", "yearly")
            onNodeWithTag("ends-on").performTextInput("23/12/2028")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/recurrences").size == 2 }
            assertEquals(
                RecurrenceRequest("bank", "salary", 185_000, "Nómina", "yearly", "2026-12-23", "2028-12-23"),
                server.body("POST /api/recurrences"),
            )
            click("edit-Gimnasio")
            click("dialog-delete")
            waitForText("Sí, detener")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("DELETE /api/recurrences/g").size == 1 }
        }

    @Test
    fun `budgets show their level and only offer categories without one`() =
        onComputer {
            val travel = CategoryDto("travel", "Viajes", "expense", "#2E9BC9")
            val server = server("/budgets", "PUT /api/budgets/travel" to { "" }, "DELETE /api/budgets/food" to { "" })
            server.answers["GET /api/categories"] = { json(listOf(food, home, travel)) }
            setContent { App(server.platform) }
            text("left-Comida", "Quedan 63,13 €")
            text("left-Casa", "Te pasas en 100,00 €")
            text("state-Casa", "Te has pasado")
            text("total-Disponible", "−36,87 €")
            click("new-budget")
            click("dialog-submit")
            waitForTag("budget-limit-error")
            onNodeWithTag("budget-limit").performTextInput("120,5")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/budgets").size == 2 }
            assertEquals(BudgetRequest(12_050), server.body("PUT /api/budgets/travel"))
            click("edit-Comida")
            click("dialog-delete")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("DELETE /api/budgets/food").size == 1 }
        }

    @Test
    fun `savings goals say what to put aside each month`() =
        onComputer {
            val trip = SavingsGoalDto("trip", "Viaje", 90_000, "2027-06-30", 10_000, 11, 13_334, "in_progress")
            val car = trip.copy(id = "car", name = "Coche", status = "reached", monthlyMinor = 0, accountId = "bank")
            val old = trip.copy(id = "old", name = "Sofá", dueOn = "2026-01-01", status = "overdue", monthlyMinor = 0)
            val done = car.copy(id = "done", name = "Moto", status = "completed", completedOn = "2026-11-02")
            val server =
                server(
                    "/goals",
                    "GET /api/goals" to { json(listOf(trip, car, old, done)) },
                    "POST /api/goals" to { json(CreatedDto("new")) },
                    "PUT /api/goals/trip" to { "" },
                    "DELETE /api/goals/trip" to { "" },
                    "POST /api/goals/car/complete" to { "" },
                    "POST /api/goals/car/reopen" to { "" },
                    "POST /api/goals/done/reopen" to { "" },
                )
            setContent { App(server.platform) }
            text("plan-Viaje", "Aparta 133,34 € al mes")
            text("plan-Coche", "Conseguido")
            text("plan-Sofá", "La fecha ya pasó y faltan 800,00 €")
            text("goals-monthly", "133,34 €")
            click("new-goal")
            click("dialog-submit")
            listOf("goal-name", "goal-target", "goal-due").forEach { waitForTag("$it-error") }
            onNodeWithTag("goal-name").performTextInput("Casa")
            onNodeWithTag("goal-target").performTextInput("5000")
            onNodeWithTag("goal-due").performTextInput("31/12/2027")
            onNodeWithTag("color-#BE185D").performScrollTo().performClick()
            onNodeWithTag("icon-home").performScrollTo().performClick()
            choose("goal-account", "bank")
            onNodeWithTag("goal-saved").assertDoesNotExist()
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/goals").size == 2 }
            assertEquals(
                SavingsGoalRequest("Casa", 500_000, "2027-12-31", 0, "bank", "home", "#BE185D"),
                server.body("POST /api/goals"),
            )
            click("edit-Viaje")
            onNodeWithTag("goal-saved").performTextReplacement("150")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/goals").size == 3 }
            assertEquals(15_000, server.body<SavingsGoalRequest>("PUT /api/goals/trip").savedMinor)
            click("edit-Viaje")
            click("dialog-delete")
            click("undo")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/goals").size == 2 }
            onNodeWithTag("plan-Moto").assertDoesNotExist()
            click("complete-Coche")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/goals/car/complete").size == 1 }
            click("undo")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/goals/car/reopen").size == 1 }
            click("reopen-Moto")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/goals/done/reopen").size == 1 }
        }

    @Test
    fun `records a transfer between accounts in use`() =
        onComputer {
            val server = server("/transactions", "POST /api/transfers" to { json(CreatedDto("new")) })
            setContent { App(server.platform) }
            click("new-transaction")
            click("kind-transfer")
            onNodeWithTag("amount").performTextInput("50")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/transactions").size == 2 }
            assertEquals(TransferRequest("bank", "cash", 5_000, "2026-12-23"), server.body("POST /api/transfers"))
            click("export")
        }

    @Test
    fun `exports the list in sight`() =
        onComputer {
            val server = server("/transactions?month=2026-12&kind=expense", "GET /api/transactions/export" to { "a,b" })
            setContent { App(server.platform) }
            click("export")
            waitUntil(timeoutMillis = PATIENCE) { server.platform.savedFiles == mapOf("budget-buddy.csv" to "a,b") }
            assertEquals("month=2026-12&kind=expense", server.sent("GET /api/transactions/export").single().query)
        }

    @Test
    fun `archives and restores accounts`() =
        onComputer {
            val server = server("/accounts", "POST /api/accounts/old/restore" to { "" })
            server.failures["POST /api/accounts/bank/archive"] = ErrorCodes.ACCOUNT_BALANCE_NOT_ZERO
            setContent { App(server.platform) }
            click("edit-Banco")
            click("dialog-delete")
            waitForTag("error")
            click("dialog-cancel")
            click("restore-Vieja")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/accounts").size == 2 }
        }

    @Test
    fun `deleting a category moves what it has`() =
        onComputer {
            val server = server("/categories", "DELETE /api/categories/food" to { "" })
            setContent { App(server.platform) }
            click("edit-Comida")
            click("dialog-delete")
            waitForTag("replacement")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) {
                server.sent("DELETE /api/categories/food").singleOrNull()?.query ==
                    "replacement=home"
            }
        }

    @Test
    fun `a statement is reviewed, imported and leaves rules`() =
        onComputer {
            val preview =
                StatementPreviewDto(
                    listOf("Fecha", "Concepto", "Importe"),
                    0,
                    1,
                    2,
                    "dd/MM/yyyy",
                    listOf(
                        StatementRowDto(
                            "2026-12-01",
                            "MERCADONA 12",
                            -5_210,
                            ruleText = "mercadona",
                            categoryId = "food",
                        ),
                        StatementRowDto("2026-12-02", "Recibo luz 0012", -4_000),
                        StatementRowDto("2026-11-02", "Recibo luz 0011", -4_100),
                        StatementRowDto("2026-12-03", "Bizum", 1_000, duplicated = true),
                        StatementRowDto(null, "Total", null),
                    ),
                )
            val server =
                server(
                    "/import",
                    "POST /api/imports/preview" to { json(preview) },
                    "POST /api/imports" to { "" },
                    "GET /api/rules" to { json(listOf(RuleDto("m", "mercadona", "food"))) },
                    "PUT /api/rules/m/category" to { "" },
                    "POST /api/rules" to { json(CreatedDto("rule")) },
                )
            server.platform.file = PickedFile("banco.csv", "YQ==")
            setContent { App(server.platform) }
            click("choose-file")
            text("import-counts", "5 filas · 1 duplicadas · 2 sin categoría")
            onNodeWithTag("import").performScrollTo().assertIsNotEnabled()
            waitForText("Elige las 2 categorías que faltan para poder importar.")
            onNodeWithTag("category-1").performScrollTo()
            choose("category-1", "home")
            waitForText("5 filas · 1 duplicadas · 0 sin categoría")
            onNodeWithTag("category-0").performScrollTo()
            choose("category-0", "home")
            onNodeWithTag("import").performScrollTo()
            click("import")
            waitForTag("import-done")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/rules").isNotEmpty() }
            assertEquals(RuleRequest("Recibo luz", "home"), server.body("POST /api/rules"))
            assertEquals(RuleCategoryRequest("home"), server.body("PUT /api/rules/m/category"))
            assertEquals(
                ImportRequest(
                    "bank",
                    listOf(
                        ImportRowDto("2026-12-01", "MERCADONA 12", -5_210, "home"),
                        ImportRowDto("2026-12-02", "Recibo luz 0012", -4_000, "home"),
                        ImportRowDto("2026-11-02", "Recibo luz 0011", -4_100, "home"),
                    ),
                ),
                server.body("POST /api/imports"),
            )
            click("choose-file")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/imports/preview").size == 2 }
            assertEquals(
                StatementRequest("bank", "YQ==", 0, 1, 2, "dd/MM/yyyy"),
                ApiJson.decodeFromString(server.sent("POST /api/imports/preview").last().body),
            )
        }

    @Test
    fun `a row can go to another account, and those that may be repeated are left out`() =
        onComputer {
            val rows =
                listOf(
                    StatementRowDto("2026-12-02", "Al cajón", -30_000),
                    StatementRowDto("2026-12-24", "Gimnasio", -3_500, categoryId = "food", similarOn = "2026-12-23"),
                    StatementRowDto("2026-12-05", "Café", -150, true, categoryId = "food", occurrence = 2),
                )
            val preview = StatementPreviewDto(listOf("Fecha", "Concepto", "Importe"), 0, 1, 2, "dd/MM/yyyy", rows)
            val server =
                server(
                    "/import",
                    "POST /api/imports/preview" to { json(preview) },
                    "POST /api/imports" to { "" },
                )
            server.platform.file = PickedFile("banco.csv", "YQ==")
            setContent { App(server.platform) }
            click("choose-file")
            waitForText("Hay otra igual el 23/12/2026")
            onNodeWithTag("category-0").performScrollTo()
            choose("category-0", "transfer-cash")
            waitForText("No cuenta como gasto")
            onNodeWithTag("include-2").performScrollTo()
            click("include-2")
            onNodeWithTag("leave-out-repeated").performScrollTo()
            click("leave-out-repeated")
            onNodeWithTag("import").performScrollTo()
            click("import")
            waitForTag("import-done")
            assertEquals(
                ImportRequest(
                    "bank",
                    listOf(
                        ImportRowDto("2026-12-02", "Al cajón", -30_000, transferAccountId = "cash"),
                        ImportRowDto("2026-12-05", "Café", -150, "food", occurrence = 2, repeated = true),
                    ),
                ),
                server.body("POST /api/imports"),
            )
            assertEquals(emptyList(), server.sent("POST /api/rules"))
        }

    @Test
    fun `rules are added and deleted`() =
        onComputer {
            val server = server("/import", "GET /api/rules" to { """[{"id":"r","text":"uber","categoryId":"food"}]""" })
            server.answers["DELETE /api/rules/r"] = { "" }
            server.failures["POST /api/rules"] = ErrorCodes.RULE_TEXT_TAKEN
            setContent { App(server.platform) }
            click("rules")
            waitForTag("rule-uber")
            onNodeWithTag("rule-text").performTextInput("uber")
            click("dialog-submit")
            onNodeWithTag("rule-category-error").assertExists()
            choose("rule-category", "food")
            click("dialog-submit")
            text("rule-text-error", "Ya tienes una regla con ese texto.")
            click("delete-uber")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/rules").size == 2 }
        }

    @Test
    fun `a new rule offers to change what was already there`() =
        onComputer {
            val server =
                server(
                    "/categories",
                    "GET /api/rules" to { "[]" },
                    "POST /api/rules" to { json(CreatedDto("rule")) },
                    "GET /api/rules/rule/matches" to { json(RuleMatchesDto(3)) },
                    "POST /api/rules/rule/apply" to { "" },
                )
            setContent { App(server.platform) }
            click("rules")
            waitForTag("rule-text")
            onNodeWithTag("rule-text").performTextInput("uber")
            choose("rule-category", "food")
            click("dialog-submit")
            waitForText("Ya tienes 3 transacciones con «uber» en otra categoría.")
            click("dialog-submit")
            waitForText("3 transacciones pasan a Comida")
            assertEquals(1, server.sent("POST /api/rules/rule/apply").size)
            onNodeWithTag("rule-offer").assertDoesNotExist()
        }

    @Test
    fun `a new password keeps this session with its new token`() =
        onComputer {
            val server = profileServer("PUT /api/me/password" to { json(SessionDto("t2")) })
            setContent { App(server.platform) }
            click("tab-password")
            waitForTag("current-password")
            onNodeWithTag("current-password").performScrollTo().performTextInput("old")
            onNodeWithTag("new-password").performTextInput("battery staple")
            onNodeWithTag("change-password").performScrollTo()
            click("change-password")
            waitForTag("password-changed")
            assertEquals("t2", server.platform.storage["bb.token"])
            assertEquals(PasswordRequest("old", "battery staple"), server.body("PUT /api/me/password"))
        }

    @Test
    fun `a personal token is shown once and can be revoked`() =
        onComputer {
            val server =
                profileServer(
                    "POST /api/me/tokens" to { json(IssuedTokenDto("new", "bb_secret")) },
                    "DELETE /api/me/tokens/a" to { "" },
                )
            setContent { App(server.platform) }
            click("tab-assistants")
            waitForTag("new-token")
            onNodeWithTag("new-token").performScrollTo()
            waitForTag("token-Portátil")
            waitForText("get_forecast")
            // In the clock of the user, not in that of the server.
            onNode(hasText("23/12/2026 11:15", substring = true)).assertExists()
            click("new-token")
            onNodeWithTag("token-name").performTextReplacement("Mi Claude")
            choose("token-scope", "read_write")
            click("dialog-submit")
            text("issued-token", "bb_secret")
            click("copy-issued-token")
            waitUntil(timeoutMillis = PATIENCE) { server.platform.copied == "bb_secret" }
            click("copy-issued-command")
            waitUntil(timeoutMillis = PATIENCE) {
                server.platform.copied
                    .orEmpty()
                    .endsWith("Bearer bb_secret\"")
            }
            assertEquals(NewTokenRequest("Mi Claude", "read_write"), server.body("POST /api/me/tokens"))
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/me/tokens").size == 2 }
            onNodeWithTag("revoke-Portátil").performScrollTo()
            click("revoke-Portátil")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("DELETE /api/me/tokens/a").size == 1 }
        }

    @Test
    fun `a new token does not take the name of another one`() =
        onComputer {
            val today = AccessTokenDto("a", "Claude", "read", "2026-12-23", "2027-06-21")
            setContent { App(profileServer("GET /api/me/tokens" to { json(listOf(today)) }).platform) }
            click("tab-assistants")
            waitUntil(timeoutMillis = PATIENCE) {
                onAllNodes(hasText("Creado hoy", substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithTag("new-token").performScrollTo()
            click("new-token")
            waitForTag("token-name")
            onNodeWithTag("token-name").assert(hasText("Claude 2"))
        }

    @Test
    fun `says when tokens expire and revokes them all after asking`() =
        onComputer {
            val tokens =
                listOf(
                    AccessTokenDto("a", "Claude", "read", "2026-12-01", "2027-05-30"),
                    AccessTokenDto("b", "Codex", "read", "2026-06-26", "2026-12-23"),
                )
            val server = profileServer("GET /api/me/tokens" to { json(tokens) }, "DELETE /api/me/tokens" to { "" })
            setContent { App(server.platform) }
            click("tab-assistants")
            waitUntil(timeoutMillis = PATIENCE) {
                onAllNodes(
                    hasText("Caduca el 30/05/2027", substring = true),
                ).fetchSemanticsNodes().isNotEmpty()
            }
            waitUntil(timeoutMillis = PATIENCE) {
                onAllNodes(
                    hasText("Caducó el 23/12/2026", substring = true),
                ).fetchSemanticsNodes().isNotEmpty()
            }
            onNodeWithTag("revoke-all").performScrollTo()
            click("revoke-all")
            waitForTag("dialog-submit")
            assertEquals(0, server.sent("DELETE /api/me/tokens").size)
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("DELETE /api/me/tokens").size == 1 }
        }

    @Test
    fun `a local AI gets the least it needs, and the user is warned`() =
        onComputer {
            val server = profileServer("POST /api/me/tokens" to { json(IssuedTokenDto("new", "bb_secret")) })
            setContent { App(server.platform) }
            click("tab-assistants")
            waitForTag("ai-warning")
            click("new-token")
            choose("token-assistant", "LM_STUDIO")
            waitUntil(timeoutMillis = PATIENCE) { onAllNodes(hasTestTag("ai-warning")).fetchSemanticsNodes().size == 2 }
            click("dialog-submit")
            waitForTag("copy-issued-command")
            assertEquals(NewTokenRequest("LM Studio", "advice"), server.body("POST /api/me/tokens"))
            click("copy-issued-command")
            waitUntil(timeoutMillis = PATIENCE) {
                "\"Authorization\": \"Bearer bb_secret\"" in
                    server.platform.copied.orEmpty()
            }
        }

    private val proposal =
        ProposalDto(
            "p1",
            "Claude",
            "categorize_transactions",
            "2026-12-23T10:15:00Z",
            listOf(ProposalDetailDto("category", "Casa"), ProposalDetailDto("amountMinor", "1250")),
            List(7) { rent.copy(id = "m$it", description = "Movimiento $it") },
        )

    @Test
    fun `what an assistant proposes is seen in the dashboard, and approved or discarded`() =
        onComputer {
            val server =
                profileServer(
                    "GET /api/me/proposals" to { json(listOf(proposal, proposal.copy(id = "p2"))) },
                    "POST /api/me/proposals/p1/approve" to { "" },
                    "DELETE /api/me/proposals/p2" to { "" },
                )
            server.platform.location = "/dashboard"
            setContent { App(server.platform) }
            click("all-proposals")
            waitForTag("proposal-p1")
            assertEquals(2, onAllNodes(hasText("Categoría: Casa")).fetchSemanticsNodes().size)
            assertEquals(2, onAllNodes(hasText("Importe: 12,50 €")).fetchSemanticsNodes().size)
            val last = hasText("Movimiento 6", substring = true)
            onNode(last).assertDoesNotExist()
            onNodeWithTag("all-of-p1").performScrollTo()
            click("all-of-p1")
            waitUntil(timeoutMillis = PATIENCE) { onAllNodes(last).fetchSemanticsNodes().size == 1 }
            onNodeWithTag("approve-p1").performScrollTo()
            click("approve-p1")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/me/proposals/p1/approve").size == 1 }
            waitForText("Cambio aprobado")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/me/proposals").size == 3 }
            onNodeWithTag("discard-p2").performScrollTo()
            click("discard-p2")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("DELETE /api/me/proposals/p2").size == 1 }
        }

    private val overview =
        FinancialOverviewDto(
            "2026-01",
            "2026-11",
            210_000,
            160_000,
            90_000,
            480_000,
            0,
            30,
            MonthAmountsDto("2026-08", 0, 0),
            emptyList(),
        )

    @Test
    fun `the user says something about their life, next to their figures`() =
        onComputer {
            val server =
                profileServer(
                    "PUT /api/me/about" to { "" },
                    "GET /api/me/about" to { json(AboutUserDto(people = 2, debtMinor = 1_250)) },
                    "GET /api/reports/overview" to { json(FinancialOverviewResponse(overview)) },
                )
            setContent { App(server.platform) }
            click("tab-about")
            waitForTag("usual-saving")
            text("usual-saving", "+500,00 €")
            text("cushion", "3,0 meses")
            onNodeWithTag("about-people").performTextReplacement("tres")
            click("about-save")
            waitForText("Revisa los números: alguno no puede ser. La nota admite hasta 500 caracteres.")
            assertEquals(0, server.sent("PUT /api/me/about").size)
            onNodeWithTag("about-people").performTextReplacement("3")
            onNodeWithTag("about-interest").performTextInput("3,25")
            choose("about-housing", "rent")
            click("about-shared")
            click("about-save")
            waitForTag("about-saved")
            val expected =
                AboutUserDto(people = 3, housing = "rent", debtMinor = 1_250, debtInterest = 325, shared = true)
            assertEquals(expected, server.body("PUT /api/me/about"))
        }

    @Test
    fun `the expenses to review say why`() =
        onComputer {
            val items =
                listOf(
                    SpendingToReviewDto("price_rise", "Netflix", home, 1_499, 1_299, 6, "2026-12-05", 17_988),
                    SpendingToReviewDto("fee", "Comisión", home, 500, null, 2, "2026-12-01", 1_000),
                    SpendingToReviewDto("duplicated", "Cena", food, 900, null, 2, "2026-12-23", 900),
                )
            val server =
                server(
                    "/recurring",
                    "GET /api/recurrences" to { "[]" },
                    "GET /api/reports/to-review" to { json(SpendingReviewDto(items, 1_499)) },
                )
            setContent { App(server.platform) }
            click("tab-review")
            waitForText("Ha subido de 12,99 € a 14,99 € al mes")
            waitForText("179,88 € al año")
            waitForText("Comisión · 2 veces este año")
            click("new-recurrence")
            waitForTag("dialog-submit")
        }

    @Test
    fun `Codex gets its own settings`() =
        onComputer {
            val server = profileServer("POST /api/me/tokens" to { json(IssuedTokenDto("new", "bb_secret")) })
            setContent { App(server.platform) }
            click("tab-assistants")
            waitForTag("new-token")
            onNodeWithTag("new-token").performScrollTo()
            click("new-token")
            choose("token-assistant", "CODEX")
            onNodeWithTag("token-name").assert(hasText("Codex"))
            click("dialog-submit")
            waitForTag("copy-issued-command")
            click("copy-issued-command")
            val expected =
                """
                [mcp_servers.budget-buddy]
                url = "http://localhost:8080/mcp"
                http_headers = { "Authorization" = "Bearer bb_secret" }
                """.trimIndent()
            waitUntil(timeoutMillis = PATIENCE) { server.platform.copied == expected }
        }

    @Test
    fun `the installed app makes backups and goes back to one after asking`() =
        onComputer {
            val installation = FakeInstallation()
            val server = profileServer()
            server.platform.installation = installation
            setContent { App(server.platform) }
            click("tab-backups")
            waitForTag("backup-now")
            onNodeWithTag("backup-now").performScrollTo()
            click("backup-now")
            waitForTag("restore-2026-12-23T10:00")
            onNodeWithTag("restore-2026-12-23T10:00").performScrollTo()
            click("restore-2026-12-23T10:00")
            waitForTag("dialog-submit")
            assertEquals(null, installation.restored)
            click("dialog-submit")
            waitForTag("restored")
            assertEquals("copy.zip", installation.restored)
            assertEquals(null, server.platform.storage["bb.token"])
        }

    @Test
    fun `backups get a password, that another computer asks for`() =
        onComputer {
            val installation = FakeInstallation()
            val server = profileServer()
            server.platform.installation = installation
            setContent { App(server.platform) }
            click("tab-backups")
            waitForTag("encrypt-backups")
            onNodeWithTag("encrypt-backups").performScrollTo()
            click("encrypt-backups")
            waitForTag("backup-password")
            onNodeWithTag("backup-password").performTextInput("correct horse")
            onNodeWithTag("backup-password-again").performTextInput("correct house")
            click("dialog-submit")
            waitForText("Las dos contraseñas no coinciden.")
            assertEquals(null, installation.password)
            onNodeWithTag("backup-password-again").performTextReplacement("correct horse")
            click("dialog-submit")
            waitForTag("backups-encrypted")
            assertEquals("correct horse", installation.password)
            waitForText("Hecha a mano · cifrada")

            installation.forgotten = true
            onNodeWithTag("restore-2026-12-23T10:00").performScrollTo()
            click("restore-2026-12-23T10:00")
            waitForTag("backup-password")
            onNodeWithTag("backup-password").performTextInput("another one")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) {
                onAllNodes(hasText("Esa no es la contraseña", substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            assertEquals(null, installation.restored)
            onNodeWithTag("backup-password").performTextReplacement("correct horse")
            click("dialog-submit")
            waitForTag("restored")
        }

    private fun profileServer(vararg more: Pair<String, () -> String>) =
        server(
            "/profile",
            "GET /api/me/tokens" to
                { json(listOf(AccessTokenDto("a", "Portátil", "read", "2026-12-01", "2027-05-30"))) },
            "GET /api/me/mcp-calls" to
                { json(listOf(McpCallDto("Portátil", "get_forecast", "2026-12-23T10:15:00Z", null))) },
            *more,
        )

    @Test
    fun `only what is missing is shown, and a category is created without leaving the import`() =
        onComputer {
            val rows =
                List(60) { StatementRowDto("2026-12-02", "Café", -150, categoryId = "food") } +
                    StatementRowDto("2026-12-02", "Veterinario", -4_000)
            val preview = StatementPreviewDto(listOf("Fecha", "Concepto", "Importe"), 0, 1, 2, "dd/MM/yyyy", rows)
            val server =
                server(
                    "/import",
                    "POST /api/imports/preview" to { json(preview) },
                    "POST /api/categories" to { json(CreatedDto("pets")) },
                )
            server.platform.file = PickedFile("banco.csv", "YQ==")
            setContent { App(server.platform) }
            click("choose-file")
            waitForTag("row-0")
            onNodeWithTag("row-60").assertDoesNotExist()
            click("see-missing")
            waitForTag("row-60")
            onNodeWithTag("row-0").assertDoesNotExist()
            choose("category-60", "new")
            waitForTag("category-name")
            onNodeWithTag("category-name").performTextInput("Mascotas")
            click("dialog-submit")
            waitForText("61 filas · 0 duplicadas · 0 sin categoría")
            onNodeWithTag("row-0").assertExists()
            onNodeWithTag("import").assertIsEnabled()
        }

    @Test
    fun `a rule changes its category, or its text`() =
        onComputer {
            val server = server("/import", "GET /api/rules" to { """[{"id":"r","text":"uber","categoryId":"food"}]""" })
            server.answers["PUT /api/rules/r/category"] = { "" }
            server.answers["GET /api/rules/r/matches"] = { json(RuleMatchesDto(2)) }
            server.answers["POST /api/rules"] = { json(CreatedDto("other")) }
            server.answers["GET /api/rules/other/matches"] = { json(RuleMatchesDto(0)) }
            server.answers["DELETE /api/rules/r"] = { "" }
            setContent { App(server.platform) }
            click("rules")
            click("edit-uber")
            choose("rule-category", "home")
            click("dialog-submit")
            waitForText("Ya tienes 2 transacciones con «uber» en otra categoría.")
            assertEquals(RuleCategoryRequest("home"), server.body("PUT /api/rules/r/category"))
            assertEquals(0, server.sent("DELETE /api/rules/r").size)
            click("leave-them")
            click("edit-uber")
            onNodeWithTag("rule-text").performTextReplacement("uber eats")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("DELETE /api/rules/r").isNotEmpty() }
            assertEquals(RuleRequest("uber eats", "food"), server.body("POST /api/rules"))
        }

    @Test
    fun `with many rules, the one that is edited and what it would change are in sight`() =
        onComputer {
            val rules = List(40) { RuleDto("r$it", "tienda $it", "food") }
            val server = server("/categories", "GET /api/rules" to { json(rules) })
            server.answers["PUT /api/rules/r39/category"] = { "" }
            server.answers["GET /api/rules/r39/matches"] = { json(RuleMatchesDto(12)) }
            server.answers["POST /api/rules/r39/apply"] = { "" }
            setContent { App(server.platform) }
            click("rules")
            waitForTag("edit-tienda 39")
            onNodeWithTag("edit-tienda 39").performScrollTo()
            click("edit-tienda 39")
            waitForTag("cancel-rule")
            onNodeWithTag("rule-text").assertIsDisplayed()
            choose("rule-category", "home")
            click("dialog-submit")
            waitForTag("rule-offer")
            onNodeWithTag("rule-offer").assertIsDisplayed()
            click("dialog-submit")
            waitForText("12 transacciones pasan a Casa")
            onNodeWithTag("rule-applied").assertIsDisplayed()
            assertEquals(1, server.sent("POST /api/rules/r39/apply").size)
        }

    @Test
    fun `the dashboard shows a year, everything or any dates`() =
        onComputer {
            val server = server("/dashboard")
            setContent { App(server.platform) }

            fun asked() = server.sent("GET /api/reports/period").last().query
            click("period-year")
            waitForText("+960,00 € en el periodo")
            text("net-worth", "1.960,00 €")
            assertEquals("from=2026-01-01&to=2026-12-23&againstFrom=2025-01-01&againstTo=2025-12-23", asked())
            text("month-change", "+960,00 € en el periodo")
            text("in-funds", "500,00 €")
            text("summary-income", "2.400,00 €")
            waitForText("+100 % frente a las mismas fechas de 2025")
            text("average-expense", "60,00 €")
            text("average-saved", "+40,00 €")
            click("tab-spending")
            waitForText("60,00 € al mes")
            onNodeWithTag("spending-Casa").assertDoesNotExist()
            click("tab-comparison")
            text("difference-Comida", "+440,00 €")
            text("difference-Casa", "−200,00 €")
            click("tab-history")
            text("evolution-saved", "+960,00 €")
            waitForTag("see-all")
            click("tab-general")

            click("period-all")
            waitUntil(timeoutMillis = PATIENCE) { asked() == "to=2026-12-23" }
            click("period")
            click("period-previous-year")
            click("period-whole-year")
            waitUntil(timeoutMillis = PATIENCE) {
                asked() ==
                    "from=2025-01-01&to=2025-12-31&againstFrom=2024-01-01&againstTo=2024-12-31"
            }
            click("period-previous")
            waitUntil(timeoutMillis = PATIENCE) { asked().startsWith("from=2024-01-01&to=2024-12-31") }

            click("period")
            click("period-dates")
            waitForTag("period-from")
            onNodeWithTag("period-from").performTextReplacement("20/05/2024")
            onNodeWithTag("period-to").performTextReplacement("10/05/2024")
            click("dialog-submit")
            waitForText("La fecha final va después de la inicial.")
            onNodeWithTag("period-to").performTextReplacement("29/05/2024")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) {
                asked() ==
                    "from=2024-05-20&to=2024-05-29&againstFrom=2024-05-10&againstTo=2024-05-19"
            }

            click("period")
            click("period-month-2")
            waitUntil(timeoutMillis = PATIENCE) {
                "month=2024-02" in
                    server.sent("GET /api/reports/summary").last().query
            }
            waitForText("Ahorras el 33 % de lo que ingresas")
        }

    @Test
    fun `without anything before there is nothing to compare with`() =
        onComputer {
            val alone = periodReport.copy(previous = null)
            val server = server("/dashboard?period=twelve", "GET /api/reports/period" to { json(alone) })
            setContent { App(server.platform) }
            click("tab-comparison")
            waitForText("Nada con lo que comparar")
        }
}
