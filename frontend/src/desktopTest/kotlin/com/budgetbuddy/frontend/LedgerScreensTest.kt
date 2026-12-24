package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.ApiJson
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.DayTotalDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.FundDto
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.OpeningBalanceRequest
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.api.ReassignRequest
import com.budgetbuddy.api.RuleCategoryRequest
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.api.SplitDto
import com.budgetbuddy.api.SplitPartDto
import com.budgetbuddy.api.SplitRequest
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.api.TransferRequest

@OptIn(ExperimentalTestApi::class)
class LedgerScreensTest {
    private val food = CategoryDto("food", "Comida", "expense", "#B54708")
    private val salary = CategoryDto("salary", "Salario", "income", "#1F5AA6")
    private var accounts =
        listOf(AccountDto("bank", "Banco", "bank", 123_450), AccountDto("visa", "Visa", "card", -5_000))
    private var categories = listOf(food, salary, CategoryDto("leisure", "Ocio", "expense", "#1F5AA6"))
    private var transactions =
        listOf(TransactionDto("t1", "bank", "Banco", food, 6_420, "2026-12-22", "Mercadona", "expense"))

    private inline fun <reified T> FakeServer.body(route: String): T = ApiJson.decodeFromString(sent(route).last().body)

    private fun server(location: String) =
        FakeServer(
            location,
            "GET /api/accounts" to { json(accounts) },
            "POST /api/accounts" to { json(CreatedDto("new")) },
            "GET /api/categories" to { json(categories) },
            "POST /api/categories" to { json(CreatedDto("new")) },
            "PUT /api/categories/food/name" to { "" },
            "PUT /api/categories/food/color" to { "" },
            "PUT /api/categories/food/icon" to { "" },
            "GET /api/transactions" to {
                json(
                    TransactionPageDto(
                        transactions,
                        transactions.size,
                        0,
                        transactions.sumOf { it.amountMinor },
                        listOf(DayTotalDto("2026-12-22", -6_420)),
                    ),
                )
            },
            "POST /api/transactions" to { json(CreatedDto("new")) },
            "PUT /api/transactions/t1" to { "" },
            "DELETE /api/transactions/t1" to { "" },
        )

    @Test
    fun `accounts show their balances and a new one is created`() =
        onComputer {
            val server = server("/accounts")
            setContent { App(server.platform) }
            waitForTag("net-worth")
            onNodeWithTag("net-worth").assertTextEquals("1.184,50 €")
            onNodeWithTag("balance-Visa").assertTextEquals("−50,00 €")
            click("new-account")
            click("dialog-submit")
            onNodeWithTag("account-name-error").assertTextEquals("Este campo es obligatorio.")
            onNodeWithTag("account-name").performTextInput("Ahorro")
            choose("account-type", "savings")
            onNodeWithTag("account-balance").performTextInput("-1.200,5")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/accounts").size == 2 }
            assertEquals(
                NewAccountRequest("Ahorro", "savings", -120_050),
                ApiJson.decodeFromString(server.sent("POST /api/accounts").single().body),
            )
        }

    @Test
    fun `the funds count in the net worth and in their account`() =
        onComputer {
            val server = server("/accounts")
            val priced = FundDto("f1", "World", "IE000ZYRH0Q7", "bank", "10", 40_000, 45_000)
            val unpriced = priced.copy(id = "f2", costMinor = 10_000, valueMinor = null)
            server.answers["GET /api/funds"] = { json(PortfolioDto(listOf(priced, unpriced))) }
            setContent { App(server.platform) }
            waitForTag("net-worth")
            onNodeWithTag("net-worth").assertTextEquals("1.734,50 €")
            onNodeWithTag("in-accounts").assertTextEquals("1.184,50 €")
            onNodeWithTag("in-funds").assertTextEquals("550,00 €")
            onNodeWithTag("unsold-gain").assertTextEquals("+50,00 €")
            onNodeWithTag("balance-Banco").assertTextEquals("1.784,50 €")
            onNode(hasText("1.234,50 €")).assertExists()
            onNodeWithTag("balance-Visa").assertTextEquals("−50,00 €")
        }

    @Test
    fun `no accounts yet`() =
        onComputer {
            accounts = emptyList()
            val server = server("/accounts")
            setContent { App(server.platform) }
            waitForText("Aún no tienes cuentas")
        }

    @Test
    fun `a repeated category name is shown next to the field`() =
        onComputer {
            val server = server("/categories")
            server.failures["POST /api/categories"] = ErrorCodes.CATEGORY_NAME_TAKEN
            setContent { App(server.platform) }
            click("new-category")
            click("category-kind-income")
            onNodeWithTag("category-name").performTextInput("Salario")
            click("color-#15803D")
            click("icon-work")
            click("dialog-submit")
            waitForText("Ya tienes una categoría con ese nombre.")
            assertEquals(
                NewCategoryRequest("Salario", "income", "#15803D", "work"),
                ApiJson.decodeFromString(server.sent("POST /api/categories").single().body),
            )
        }

    @Test
    fun `editing a category sends only what changed`() =
        onComputer {
            val server = server("/categories")
            setContent { App(server.platform) }
            click("edit-Comida")
            click("color-#15803D")
            click("icon-food")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/categories").size == 2 }
            assertEquals(1, server.sent("PUT /api/categories/food/color").size)
            assertEquals(1, server.sent("PUT /api/categories/food/icon").size)
            assertEquals(0, server.sent("PUT /api/categories/food/name").size)
        }

    @Test
    fun `records a transaction after correcting the form`() =
        onComputer {
            val server = server("/transactions")
            setContent { App(server.platform) }
            waitForText("1 transacción · Ingresos 0,00 € · Gastos 64,20 €")
            waitForText("22 de diciembre")
            onNodeWithTag("day-2026-12-22").assertTextEquals("−64,20 €")
            click("new-transaction")
            onNodeWithTag("amount").performTextInput("abc")
            onNodeWithTag("date").performTextReplacement("31/02/2026")
            click("dialog-submit")
            waitForTag("amount-error")
            onNodeWithTag("date-error").assertTextEquals("Escribe una fecha válida, como 23/12/2026.")
            onNodeWithTag("amount").performTextReplacement("12,5")
            onNodeWithTag("date").performTextReplacement("05/12/2026")
            click("kind-income")
            choose("account", "visa")
            onNodeWithTag("description").performTextInput("Premio")
            // Nothing chooses the category for the user.
            onNodeWithTag("category-error").assertExists()
            choose("category", "salary")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/transactions").size == 2 }
            assertEquals(
                TransactionRequest("visa", "salary", 1_250, "2026-12-05", "Premio"),
                ApiJson.decodeFromString(server.sent("POST /api/transactions").single().body),
            )
            waitForText("Ingreso guardado")
            onNodeWithTag("undo").assertDoesNotExist()
        }

    @Test
    fun `a date is chosen in the calendar and the account of last time comes first`() =
        onComputer {
            val server = server("/transactions")
            server.platform.write("bb.last-account", "visa")
            setContent { App(server.platform) }
            click("new-transaction")
            onNodeWithTag("amount").assertIsFocused().performTextInput("3")
            click("date-calendar")
            click("date-previous-month")
            click("date-day-30")
            onNodeWithTag("date").assert(hasText("30/11/2026"))
            choose("category", "food")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/transactions").size == 1 }
            val sent = ApiJson.decodeFromString<TransactionRequest>(server.sent("POST /api/transactions").single().body)
            assertEquals("visa" to "2026-11-30", sent.accountId to sent.date)
        }

    @Test
    fun `the rules of the user propose the category`() =
        onComputer {
            val server = server("/transactions")
            val rules = listOf(RuleDto("1", "merca", "salary"), RuleDto("2", "mercadona", "food"))
            server.answers["GET /api/rules"] = { json(rules + RuleDto("3", "mercado", "leisure")) }
            setContent { App(server.platform) }
            click("new-transaction")
            onNodeWithTag("amount").performTextInput("3")
            onNodeWithTag("description").performTextInput("MERCADONA 24")
            waitForText("Por tu regla «mercadona»")
            choose("category", "leisure")
            onNodeWithTag("category-rule").assertDoesNotExist()
            click("dialog-submit")
            waitForText("Gasto guardado")
            val sent = server.sent("POST /api/transactions").single().body
            assertEquals("leisure", ApiJson.decodeFromString<TransactionRequest>(sent).categoryId)
        }

    @Test
    fun `deletes a transaction only after confirming`() =
        onComputer {
            val server = server("/transactions")
            setContent { App(server.platform) }
            click("edit-Mercadona")
            click("dialog-delete")
            waitForText("Sí, borrar")
            assertEquals(0, server.sent("DELETE /api/transactions/t1").size)
            click("dialog-submit")
            waitForText("Mercadona borrada")
            assertEquals(1, server.sent("DELETE /api/transactions/t1").size)
            server.answers["POST /api/transactions/t1/restore"] = { "" }
            click("undo")
            waitForText("Deshecho")
            assertEquals(1, server.sent("POST /api/transactions/t1/restore").size)
            waitUntil(timeoutMillis = PATIENCE) { server.sent("GET /api/transactions").size == 3 }
            // And it goes away by itself, after some seconds that take longer to simulate on a busy computer.
            waitUntil(timeoutMillis = 10_000) { onAllNodes(hasTestTag("notice")).fetchSemanticsNodes().isEmpty() }
        }

    @Test
    fun `if something cannot be undone, the notice says why`() =
        onComputer {
            val server = server("/transactions")
            server.failures["POST /api/transactions/t1/restore"] = ErrorCodes.ACCOUNT_ARCHIVED
            setContent { App(server.platform) }
            click("edit-Mercadona")
            click("dialog-delete")
            click("dialog-submit")
            click("undo")
            waitForText("La cuenta está archivada. Restáurala para usarla.")
            click("dismiss-notice")
            onNodeWithTag("notice").assertDoesNotExist()
        }

    @Test
    fun `after a search the list goes back to this month`() =
        onComputer {
            val server = server("/transactions")
            setContent { App(server.platform) }
            waitForTag("filter-text")
            onNodeWithTag("filter-text").performTextInput("merca")
            waitUntil(timeoutMillis = PATIENCE) { "text=merca" in server.sent("GET /api/transactions").last().query }
            click("filter-text-clear")
            waitUntil(timeoutMillis = PATIENCE) { "month=2026-12" in server.sent("GET /api/transactions").last().query }
        }

    @Test
    fun `a transaction is duplicated with the date of today`() =
        onComputer {
            val server = server("/transactions")
            setContent { App(server.platform) }
            click("edit-Mercadona")
            click("duplicate")
            waitForText("Nueva transacción")
            click("dialog-submit")
            waitForText("Gasto guardado")
            assertEquals(
                TransactionRequest("bank", "food", 6_420, "2026-12-23", "Mercadona"),
                ApiJson.decodeFromString(server.sent("POST /api/transactions").single().body),
            )
        }

    @Test
    fun `a purchase is divided and the first category takes what is left`() =
        onComputer {
            transactions = transactions.map { it.copy(isPart = true) }
            val server = server("/transactions")
            server.answers["POST /api/transactions/t1/split"] = { json(SplitDto(listOf("t1", "t2"))) }
            setContent { App(server.platform) }
            waitForText("Dividida")
            click("edit-Mercadona")
            click("add-part")
            click("dialog-submit")
            onNodeWithTag("part-0-category-error").assertExists()
            onNodeWithTag("part-0-amount-error").assertExists()
            choose("part-0-category", "leisure")
            onNodeWithTag("part-0-amount").performTextInput("70")
            onNodeWithTag("rest").assertTextEquals("Las partes suman más que el total.")
            onNodeWithTag("part-0-amount").performTextReplacement("14,20")
            onNodeWithTag("rest").assertTextEquals("El resto, 50,00 €, va a Comida.")
            click("add-part")
            click("part-1-remove")
            click("dialog-submit")
            waitForText("Gasto guardado")
            val parts = listOf(SplitPartDto("food", 5_000), SplitPartDto("leisure", 1_420))
            assertEquals(
                SplitRequest("bank", "2026-12-22", "Mercadona", parts),
                ApiJson.decodeFromString(server.sent("POST /api/transactions/t1/split").single().body),
            )
        }

    @Test
    fun `several transactions change their category, and back`() =
        onComputer {
            val taxi = CategoryDto("taxi", "Taxi", "expense", "#1F5AA6")
            categories = categories + taxi
            transactions = transactions +
                TransactionDto("t2", "bank", "Banco", taxi, 900, "2026-12-22", "Uber", "expense") +
                TransactionDto("t3", "bank", "Banco", salary, 900, "2026-12-22", "Premio", "income") +
                TransactionDto("t4", "bank", "Banco", null, 900, "2026-12-22", "Hucha", "transfer", "visa", "Visa")
            val server = server("/transactions")
            server.answers["POST /api/transactions/category"] = { "" }
            setContent { App(server.platform) }
            click("select")
            click("mark-Uber")
            // Only those of the same kind can go with it.
            onNodeWithTag("mark-Premio").assertDoesNotExist()
            onNodeWithTag("mark-Hucha").assertDoesNotExist()
            click("select-page")
            onNodeWithTag("selected-count").assertTextEquals("2 marcadas")
            click("change-category")
            click("dialog-submit")
            onNodeWithTag("category-error").assertExists()
            choose("category", "leisure")
            click("dialog-submit")
            waitForText("2 transacciones pasan a Ocio")
            onNodeWithTag("selection").assertDoesNotExist()
            click("undo")
            waitForText("Deshecho")
            val sent = server.sent("POST /api/transactions/category")
            assertEquals(
                listOf(
                    ReassignRequest(listOf("t2", "t1"), "leisure"),
                    ReassignRequest(listOf("t2"), "taxi"),
                    ReassignRequest(listOf("t1"), "food"),
                ),
                sent.map { ApiJson.decodeFromString(it.body) },
            )
        }

    @Test
    fun `filters go to the server and stay when coming back`() =
        onComputer {
            val server = server("/transactions")
            setContent { App(server.platform) }
            waitForTag("filter-category")
            assertTrue("month=2026-12" in server.sent("GET /api/transactions").single().query)
            choose("filter-category", "food")
            waitUntil(timeoutMillis = PATIENCE) { "category=food" in server.sent("GET /api/transactions").last().query }
            onNodeWithTag("filter-text").performTextInput("merca dona")
            waitUntil(timeoutMillis = PATIENCE) { "text=merca" in server.sent("GET /api/transactions").last().query }
            assertTrue("month" !in server.sent("GET /api/transactions").last().query)
            click("nav-accounts")
            waitForTag("net-worth")
            click("nav-transactions")
            waitForTag("clear-filters")
            assertTrue("category=food" in server.platform.location)
            click("clear-filters")
            waitUntil(timeoutMillis = PATIENCE) { "category" !in server.sent("GET /api/transactions").last().query }
        }

    @Test
    fun `a transaction can be recorded from outside the window`() =
        onComputer {
            val server = server("/accounts")
            setContent { App(server.platform) }
            waitForTag("net-worth")
            server.platform.newTransaction()
            waitForTag("dialog-body")
            click("dialog-cancel")
            waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithTag("dialog-body").fetchSemanticsNodes().isEmpty() }
            // It is over the page the user had.
            onNodeWithTag("net-worth").assertExists()
        }

    @Test
    fun `the opening balance is changed in the account`() =
        onComputer {
            accounts = listOf(AccountDto("visa", "Visa", "card", -5_000, openingBalanceMinor = -2_000))
            val server = server("/accounts")
            server.answers["PUT /api/accounts/visa/opening-balance"] = { "" }
            setContent { App(server.platform) }
            click("edit-Visa")
            waitForTag("account-balance")
            onNodeWithTag("account-balance").assertTextEquals("−20,00")
            onNodeWithTag("account-balance").performTextReplacement("mucho")
            click("dialog-submit")
            onNodeWithTag("account-balance-error").assertExists()
            onNodeWithTag("account-balance").performTextReplacement("100")
            onNodeWithTag("opening-note").assertTextEquals("Con ese saldo inicial, hoy tendría 70,00 €.")
            click("dialog-submit")
            waitForText("Guardado")
            assertEquals(OpeningBalanceRequest(10_000), server.body("PUT /api/accounts/visa/opening-balance"))
            assertEquals(0, server.sent("PUT /api/accounts/visa/name").size)
        }

    @Test
    fun `an expense becomes a transfer, and a transfer an income of the account it reached`() =
        onComputer {
            transactions = transactions +
                TransactionDto("t4", "bank", "Banco", null, 900, "2026-12-22", "Hucha", "transfer", "visa", "Visa")
            val server = server("/transactions")
            server.answers["POST /api/transactions/t1/transfer"] = { json(CreatedDto("new")) }
            server.answers["POST /api/transfers/t4/transaction"] = { json(CreatedDto("new")) }
            setContent { App(server.platform) }
            click("edit-Mercadona")
            onNodeWithTag("converts").assertDoesNotExist()
            click("kind-transfer")
            onNodeWithTag("converts").assertExists()
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/transactions/t1/transfer").isNotEmpty() }
            assertEquals(
                TransferRequest("bank", "visa", 6_420, "2026-12-22", "Mercadona"),
                server.body("POST /api/transactions/t1/transfer"),
            )
            click("edit-Hucha")
            click("kind-income")
            choose("category", "salary")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/transfers/t4/transaction").isNotEmpty() }
            assertEquals(
                TransactionRequest("visa", "salary", 900, "2026-12-22", "Hucha"),
                server.body("POST /api/transfers/t4/transaction"),
            )
        }

    @Test
    fun `changing a category offers to change the others of the same shop, and the rule`() =
        onComputer {
            transactions = transactions +
                TransactionDto("t2", "bank", "Banco", food, 900, "2026-12-20", "Mercadona 12", "expense")
            val server = server("/transactions")
            server.answers["GET /api/rules"] = { json(listOf(RuleDto("r", "mercadona", "food"))) }
            server.answers["PUT /api/rules/r/category"] = { "" }
            server.answers["POST /api/transactions/category"] = { "" }
            setContent { App(server.platform) }
            click("edit-Mercadona")
            choose("category", "leisure")
            click("dialog-submit")
            waitForText("¿Cambiar también las demás?")
            assertEquals(1, server.sent("PUT /api/transactions/t1").size)
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("POST /api/transactions/category").isNotEmpty() }
            assertEquals(ReassignRequest(listOf("t2"), "leisure"), server.body("POST /api/transactions/category"))
            assertEquals(RuleCategoryRequest("leisure"), server.body("PUT /api/rules/r/category"))
        }

    @Test
    fun `without others like it, the rule is offered all the same`() =
        onComputer {
            transactions = transactions.map { it.copy(description = "Mercadona Valencia") }
            val server = server("/transactions")
            server.answers["GET /api/rules"] =
                { json(listOf(RuleDto("r", "mercadona", "food"), RuleDto("i", "mercadona valencia", "salary"))) }
            server.answers["PUT /api/rules/r/category"] = { "" }
            setContent { App(server.platform) }
            click("edit-Mercadona Valencia")
            choose("category", "leisure")
            click("dialog-submit")
            waitForText("¿Cambiar también la regla?")
            assertEquals(0, server.sent("PUT /api/rules/r/category").size)
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("PUT /api/rules/r/category").isNotEmpty() }
            assertEquals(RuleCategoryRequest("leisure"), server.body("PUT /api/rules/r/category"))
        }

    @Test
    fun `after changing several, their rules are offered too`() =
        onComputer {
            transactions = transactions +
                TransactionDto("t2", "bank", "Banco", food, 900, "2026-12-22", "Uber", "expense")
            val server = server("/transactions")
            server.answers["GET /api/rules"] =
                { json(listOf(RuleDto("r", "mercadona", "food"), RuleDto("u", "uber", "leisure"))) }
            server.answers["PUT /api/rules/r/category"] = { "" }
            server.answers["POST /api/transactions/category"] = { "" }
            setContent { App(server.platform) }
            click("select")
            click("mark-Uber")
            click("select-page")
            click("change-category")
            choose("category", "leisure")
            click("dialog-submit")
            waitForTag("stale-rules")
            click("dialog-submit")
            waitUntil(timeoutMillis = PATIENCE) { server.sent("PUT /api/rules/r/category").isNotEmpty() }
            assertEquals(RuleCategoryRequest("leisure"), server.body("PUT /api/rules/r/category"))
            assertEquals(0, server.sent("PUT /api/rules/u/category").size)
        }

    @Test
    fun `the transactions of any period, also while searching`() =
        onComputer {
            val server = server("/transactions")
            setContent { App(server.platform) }

            fun asked() = server.sent("GET /api/transactions").last().query
            click("period")
            click("period-pill-year")
            waitUntil(timeoutMillis = PATIENCE) { "from=2026-01-01&to=2026-12-23" in asked() }
            click("period")
            repeat(2) { click("period-previous-year") }
            click("period-whole-year")
            waitUntil(timeoutMillis = PATIENCE) { "from=2024-01-01&to=2024-12-31" in asked() }
            onNodeWithTag("filter-text").performTextInput("merca")
            waitUntil(timeoutMillis = PATIENCE) { "text=merca" in asked() }
            assertTrue("from=2024-01-01&to=2024-12-31" in asked())
            click("clear-filters")
            waitUntil(timeoutMillis = PATIENCE) { "month=2026-12" in asked() }
        }
}
