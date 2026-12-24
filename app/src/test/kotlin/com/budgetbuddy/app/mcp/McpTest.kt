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
}
