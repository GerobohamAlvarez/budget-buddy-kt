package com.budgetbuddy.app.mcp

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long

import io.ktor.client.plugins.sse.SSE
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.modelcontextprotocol.kotlin.sdk.client.Client
import io.modelcontextprotocol.kotlin.sdk.client.StreamableHttpClientTransport
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.McpException
import org.junit.jupiter.api.Test

import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.RecurrenceRequest
import com.budgetbuddy.app.ApiTest

/** The MCP server through the official client, as Claude uses it. */
class McpTest : ApiTest() {
    private suspend fun ApplicationTestBuilder.assistant(
        user: BudgetBuddyClient,
        scope: String,
    ): Client {
        val token = user.issueAccessToken(NewTokenRequest("Claude", scope)).token
        val http = createClient { install(SSE) }
        return Client(Implementation("test", "1")).apply {
            connect(
                StreamableHttpClientTransport(http, "http://localhost/mcp", requestBuilder = {
                    bearerAuth(token)
                    header(HttpHeaders.Host, "localhost")
                }),
            )
        }
    }

    private suspend fun Client.ask(
        tool: String,
        vararg arguments: Pair<String, Any?>,
    ): JsonObject {
        val result = callTool(tool, mapOf(*arguments))
        assertTrue(result.isError != true, "$tool: ${result.content}")
        return result.structuredContent!!
    }

    private suspend fun Client.errorOf(
        tool: String,
        vararg arguments: Pair<String, Any?>,
    ): String {
        val result = callTool(tool, mapOf(*arguments))
        assertEquals(true, result.isError)
        return result.structuredContent!!
            .getValue("code")
            .jsonPrimitive.content
    }

    private suspend fun BudgetBuddyClient.setUp() {
        openAccount(NewAccountRequest("Bank", "bank", 10_000))
        createCategory(NewCategoryRequest("Food", "expense", "#1F5AA6"))
        createCategory(NewCategoryRequest("Home", "expense", "#1F5AA6"))
        createCategory(NewCategoryRequest("Pay", "income", "#1F5AA6"))
    }

    @Test
    fun `every tool works for the user of the token`() =
        api {
            val ana = signedIn("ana").apply { setUp() }
            val claude = assistant(ana, "read_write")
            assertEquals(
                MCP_TOOLS.map { it.name }.toSet(),
                claude
                    .listTools()
                    .tools
                    .map { it.name }
                    .toSet(),
            )
            val lunch =
                claude
                    .ask(
                        "record_expense",
                        "amountMinor" to 1_250,
                        "account" to "bank",
                        "category" to "food",
                        "description" to "Lunch",
                    ).getValue("id")
                    .jsonPrimitive.content
            claude.ask("record_income", "amountMinor" to 5_000, "account" to "Bank", "category" to "Pay")
            assertEquals(13_750, ana.accounts().single().balanceMinor)
            claude.ask("categorize_transaction", "transactionId" to lunch, "category" to "Home")
            val listed =
                claude
                    .ask(
                        "list_transactions",
                        "category" to "home",
                        "text" to "lun",
                    ).getValue("items")
                    .jsonArray
            assertEquals(
                lunch,
                listed
                    .single()
                    .jsonObject
                    .getValue("id")
                    .jsonPrimitive.content,
            )
            val summary = claude.ask("get_monthly_summary").getValue("current").jsonObject
            assertEquals(1_250, summary.getValue("expenseMinor").jsonPrimitive.long)
            assertEquals(
                1,
                claude
                    .ask("get_spending_by_category")
                    .getValue("spending")
                    .jsonArray.size,
            )
            ana.setBudget(ana.categories().single { it.name == "Home" }.id, 1_000)
            val budget =
                claude
                    .ask("get_budget_status")
                    .getValue("budgets")
                    .jsonArray
                    .single()
                    .jsonObject
            assertEquals("exceeded", budget.getValue("level").jsonPrimitive.content)
            assertEquals(
                1,
                claude
                    .ask("list_accounts")
                    .getValue("accounts")
                    .jsonArray.size,
            )
            assertTrue(
                claude
                    .ask("list_categories", "kind" to "income")
                    .getValue("categories")
                    .jsonArray.size > 1,
            )
            assertTrue("forecast" in claude.ask("get_forecast"))
            assertEquals(
                0,
                claude
                    .ask("get_holdings")
                    .getValue("funds")
                    .jsonArray.size,
            )
            val food = ana.categories().single { it.name == "Food" }.id
            val today =
                java.time.LocalDate
                    .now(backend.clock)
                    .toString()
            ana.createRecurrence(RecurrenceRequest(ana.accounts().single().id, food, 750, "Rent", "monthly", today))
            val pending =
                ana
                    .transactions()
                    .items
                    .single { it.status == "pending" }
                    .id
            assertTrue(
                claude
                    .ask("mark_recurring_paid", "transactionId" to pending)
                    .getValue("ok")
                    .jsonPrimitive.boolean,
            )
            assertEquals(13_000, ana.accounts().single().balanceMinor)
        }

    @Test
    fun `a read token cannot write`() =
        api {
            val ana = signedIn("ana").apply { setUp() }
            val claude = assistant(ana, "read")
            assertEquals(
                MCP_TOOLS.filter { !it.writes }.map { it.name }.toSet(),
                claude
                    .listTools()
                    .tools
                    .map { it.name }
                    .toSet(),
            )
            assertFailsWith<McpException> {
                claude.callTool("record_expense", mapOf("amountMinor" to 1, "account" to "Bank", "category" to "Food"))
            }
            assertEquals(0, ana.transactions().total)
        }

    @Test
    fun `business errors have their code, and nobody reaches the data of others`() =
        api {
            val ana = signedIn("ana").apply { setUp() }
            val claude = assistant(ana, "read_write")
            val eva = assistant(signedIn("eva"), "read_write")
            val expense = arrayOf("account" to "Bank", "category" to "Food")
            assertEquals(ErrorCodes.INVALID_AMOUNT, claude.errorOf("record_expense", "amountMinor" to 0, *expense))
            assertEquals(ErrorCodes.INVALID_REQUEST, claude.errorOf("record_expense", *expense))
            assertEquals(ErrorCodes.CATEGORY_NOT_FOUND, claude.errorOf("record_income", "amountMinor" to 1, *expense))
            assertEquals(ErrorCodes.INVALID_REQUEST, claude.errorOf("get_monthly_summary", "month" to "soon"))
            assertEquals(ErrorCodes.ACCOUNT_NOT_FOUND, eva.errorOf("record_expense", "amountMinor" to 1, *expense))
            val lunch =
                claude
                    .ask("record_expense", "amountMinor" to 1, *expense)
                    .getValue("id")
                    .jsonPrimitive.content
            assertEquals(ErrorCodes.NOT_FOUND, eva.errorOf("mark_recurring_paid", "transactionId" to lunch))
            assertEquals(
                ErrorCodes.NOT_FOUND,
                eva.errorOf(
                    "categorize_transaction",
                    "transactionId" to lunch,
                    "category" to "x",
                ),
            )
            val calls = ana.mcpCalls()
            assertEquals(listOf("record_expense", "get_monthly_summary"), calls.take(2).map { it.tool })
            assertEquals(listOf(null, ErrorCodes.INVALID_REQUEST), calls.take(2).map { it.errorCode })
        }

    @Test
    fun `only a personal token that is not revoked gets in`() =
        api {
            val ana = signedIn("ana")
            val issued = ana.issueAccessToken(NewTokenRequest("Claude", "read"))
            val session = anonymous().login(com.budgetbuddy.api.LoginRequest("ana@example.com", PASSWORD)).token
            val body = """{"jsonrpc":"2.0","id":1,"method":"tools/list"}"""

            suspend fun status(
                token: String?,
                path: String = "/mcp",
            ) = client
                .post(path) {
                    token?.let { bearerAuth(it) }
                    header(HttpHeaders.Host, "localhost")
                    header(HttpHeaders.Accept, "application/json, text/event-stream")
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }.status
            assertEquals(HttpStatusCode.OK, status(issued.token))
            for (token in listOf(null, "bb_nonsense", session)) assertEquals(HttpStatusCode.Unauthorized, status(token))
            // Other ways to write its address.
            for (path in listOf(
                "http://localhost//mcp",
                "/%6dcp",
            )) {
                assertEquals(HttpStatusCode.Unauthorized, status(null, path))
            }
            ana.revokeAccessToken(issued.id)
            assertEquals(HttpStatusCode.Unauthorized, status(issued.token))
        }

    private suspend fun Client.idOf(
        tool: String,
        vararg arguments: Pair<String, Any?>,
    ): String = ask(tool, *arguments).getValue("id").jsonPrimitive.content

    private suspend fun Client.count(
        tool: String,
        list: String,
        vararg arguments: Pair<String, Any?>,
    ): Int = ask(tool, *arguments).getValue(list).jsonArray.size

    @Test
    fun `organizes accounts, transfers, categories and rules`() =
        api {
            val ana = signedIn("ana").apply { setUp() }
            ana.openAccount(NewAccountRequest("Savings", "savings"))
            val claude = assistant(ana, "read_write")
            claude.ask("set_opening_balance", "account" to "bank", "amountMinor" to 20_000)
            val move =
                claude.idOf(
                    "create_transfer",
                    "amountMinor" to 5_000,
                    "fromAccount" to "Bank",
                    "toAccount" to "Savings",
                )
            claude.ask("update_transfer", "transferId" to move, "amountMinor" to 6_000, "date" to "2026-01-10")
            assertEquals(listOf(14_000L, 6_000L), ana.accounts().map { it.balanceMinor })
            val expense = claude.idOf("convert_transaction", "id" to move, "to" to "expense", "category" to "Food")
            assertEquals(listOf(14_000L, 0L), ana.accounts().map { it.balanceMinor })
            assertEquals(
                "2026-01-10",
                ana
                    .transactions()
                    .items
                    .single()
                    .date,
            )
            val again = arrayOf("to" to "transfer", "otherAccount" to "Savings")
            val transfer = claude.idOf("convert_transaction", "id" to expense, *again)
            assertEquals(ErrorCodes.INVALID_REQUEST, claude.errorOf("convert_transaction", "id" to transfer, *again))
            assertEquals(ErrorCodes.NOT_FOUND, claude.errorOf("convert_transaction", "id" to expense, *again))
            val salary = arrayOf("to" to "income", "category" to "Pay")
            claude.ask("convert_transaction", "id" to transfer, *salary)
            assertEquals(listOf(20_000L, 6_000L), ana.accounts().map { it.balanceMinor })

            claude.ask("create_category", "name" to "Pets", "kind" to "expense", "icon" to "gift")
            assertEquals("gift", ana.categories().single { it.name == "Pets" }.icon)
            assertEquals(
                ErrorCodes.CATEGORY_NAME_TAKEN,
                claude.errorOf("create_category", "name" to "pets", "kind" to "expense"),
            )
        }

    @Test
    fun `categorizes many at once, after showing what would change`() =
        api {
            val ana = signedIn("ana").apply { setUp() }
            val claude = assistant(ana, "read_write")
            val expense = arrayOf("account" to "Bank", "amountMinor" to 100, "description" to "Kiwoko")
            val ids = List(3) { claude.idOf("record_expense", *expense, "category" to if (it == 2) "Home" else "Food") }
            val income =
                claude.idOf("record_income", "account" to "Bank", "amountMinor" to 100, "category" to "Pay")
            val toHome = arrayOf("transactionIds" to ids, "category" to "Home")

            suspend fun atHome() = ana.transactions().items.count { it.category?.name == "Home" }
            assertEquals(2, claude.count("categorize_transactions", "changes", *toHome, "dryRun" to true))
            assertEquals(1, atHome())
            assertEquals(2, claude.count("categorize_transactions", "changes", *toHome))
            assertEquals(3, atHome())
            val mixed = arrayOf("transactionIds" to ids + income, "category" to "Food")
            assertEquals(ErrorCodes.WRONG_KIND, claude.errorOf("categorize_transactions", *mixed))
            assertEquals(
                ErrorCodes.INVALID_REQUEST,
                claude.errorOf(
                    "categorize_transactions",
                    "transactionIds" to emptyList<String>(),
                    "category" to "Food",
                ),
            )
            val eva = assistant(signedIn("eva"), "read_write")
            assertEquals(ErrorCodes.NOT_FOUND, eva.errorOf("categorize_transactions", *toHome))
            assertEquals(3, atHome())

            val rule = claude.ask("create_rule", "text" to "kiwoko", "category" to "Food")
            assertEquals("3", rule.getValue("matches").jsonPrimitive.content)
            assertEquals(3, atHome())
            claude.ask("create_rule", "text" to "kiwo", "category" to "Food", "applyToExisting" to true)
            assertEquals(2, claude.count("list_rules", "rules"))
        }

    @Test
    fun `lists by account, kind and days, in pages`() =
        api {
            val ana = signedIn("ana").apply { setUp() }
            ana.openAccount(NewAccountRequest("Savings", "savings"))
            val claude = assistant(ana, "read_write")
            (1..4).forEach {
                val date = "2026-01-0$it"
                claude.ask(
                    "record_expense",
                    "account" to "Bank",
                    "amountMinor" to it,
                    "category" to "Food",
                    "date" to date,
                )
            }
            val move = arrayOf("amountMinor" to 5, "fromAccount" to "Bank", "toAccount" to "Savings")
            claude.ask("create_transfer", *move, "date" to "2026-01-05")

            suspend fun listed(vararg filters: Pair<String, Any?>) =
                claude.count("list_transactions", "items", *filters)
            assertEquals(5, listed())
            assertEquals(1, listed("account" to "Savings"))
            assertEquals(4, listed("kind" to "expense"))
            assertEquals(3, listed("from" to "2026-01-02", "to" to "2026-01-04"))
            assertEquals(2, listed("limit" to 2))
            assertEquals(1, listed("limit" to 2, "offset" to 4))
            assertEquals(ErrorCodes.INVALID_REQUEST, claude.errorOf("list_transactions", "limit" to 101))
            assertEquals(ErrorCodes.INVALID_REQUEST, claude.errorOf("list_transactions", "from" to "soon"))
        }
}
