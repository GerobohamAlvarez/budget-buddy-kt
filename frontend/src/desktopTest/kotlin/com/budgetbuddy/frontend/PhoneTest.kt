package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.api.StatementPreviewDto
import com.budgetbuddy.api.StatementRowDto
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.api.TransactionRequest

/** The app in a window as wide as that of a phone. */
@OptIn(ExperimentalTestApi::class)
class PhoneTest {
    private val food = CategoryDto("food", "Comida", "expense", "#BE185D", 2, "food")
    private val salary = CategoryDto("salary", "Salario", "income", "#15803D", 0, "work")
    private val pending =
        TransactionDto("r1", "bank", "Banco", food, 1_299, "2026-12-23", "Cena", "expense", status = "pending")

    private fun server(
        location: String,
        vararg more: Pair<String, () -> String>,
    ) = FakeServer(
        location,
        "GET /api/accounts" to { json(listOf(AccountDto("bank", "Banco", "bank", 123_450))) },
        "GET /api/categories" to { json(listOf(food, salary)) },
        "GET /api/budgets" to { json(listOf(BudgetDto(food, 50_000, 43_687, 87, "warning"))) },
        "GET /api/recurrences" to { "[]" },
        "GET /api/goals" to { "[]" },
        "GET /api/funds" to { json(PortfolioDto(emptyList())) },
        "GET /api/transactions" to { json(TransactionPageDto(listOf(pending), 1, 0, 0)) },
        *more,
    )

    private fun ComposeUiTest.show(server: FakeServer) =
        setContent { Box(Modifier.size(390.dp, 760.dp)) { App(server.platform) } }

    @Test
    fun `the pages that are not in the bar open from More and go back to it`() =
        runComposeUiTest {
            val server = server("/budgets")
            show(server)
            waitForTag("total-Disponible")
            onNodeWithTag("total-Disponible").assertTextEquals("63,13 €")
            onNodeWithTag("nav-budgets").assertIsSelected()
            click("nav-more")
            waitForText("1 por confirmar")
            click("nav-accounts")
            waitForTag("edit-Banco")
            onNodeWithTag("nav-more").assertIsSelected()
            click("back")
            waitForTag("nav-recurring")
            assertEquals("/more", server.platform.location)
            click("nav-recurring")
            waitForTag("pay-Cena")
            click("back")
            waitForTag("logout")
        }

    @Test
    fun `the button of the bar records a transaction and the page loads again`() =
        runComposeUiTest {
            val server = server("/transactions", "POST /api/transactions" to { json(CreatedDto("new")) })
            show(server)
            waitForText("Comida · Banco")
            click("bar-new")
            waitForTag("amount")
            onNodeWithTag("amount").performTextInput("12,5")
            choose("category", "food")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/transactions").size == 2 }
            assertEquals(
                TransactionRequest("bank", "food", 1_250, "2026-12-23", ""),
                ApiJson.decodeFromString(server.sent("POST /api/transactions").single().body),
            )
        }

    @Test
    fun `the search opens and the categories are shown by kind`() =
        runComposeUiTest {
            val server = server("/transactions")
            show(server)
            waitForTag("period")
            click("search")
            waitForTag("filter-text")
            onNodeWithTag("filter-text").performTextInput("cena")
            waitUntil(timeoutMillis = PATIENCE) { "text=cena" in server.sent("GET /api/transactions").last().query }
            runOnIdle { server.platform.goTo("/categories") }
            waitForTag("edit-Comida")
            click("filter-kind-income")
            waitForTag("edit-Salario")
            waitUntil(
                timeoutMillis = PATIENCE,
            ) { onAllNodes(hasTestTag("edit-Comida")).fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun `a statement is reviewed as a list, with what is missing first`() =
        runComposeUiTest {
            val rows =
                listOf(
                    StatementRowDto("2026-12-01", "MERCADONA", -5_210, ruleText = "mercadona", categoryId = "food"),
                    StatementRowDto("2026-12-02", "Luz", -4_000),
                )
            val preview = StatementPreviewDto(listOf("Fecha", "Concepto", "Importe"), 0, 1, 2, "dd/MM/yyyy", rows)
            val server = server("/import", "POST /api/imports/preview" to { json(preview) })
            server.platform.file = PickedFile("banco.csv", "YQ==")
            show(server)
            click("choose-file")
            waitForText("Falta una categoría")
            onNodeWithTag("import").performScrollTo().assertIsNotEnabled()
            onNodeWithTag("category-1").performScrollTo()
            choose("category-1", "food")
            waitForText("2 filas · 0 duplicadas · 0 sin categoría")
        }
}
