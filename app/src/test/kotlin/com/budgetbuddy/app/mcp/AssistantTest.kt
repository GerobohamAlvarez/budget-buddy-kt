package com.budgetbuddy.app.mcp

import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

import io.ktor.client.plugins.sse.SSE
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.server.testing.ApplicationTestBuilder
import io.modelcontextprotocol.kotlin.sdk.client.Client
import io.modelcontextprotocol.kotlin.sdk.client.StreamableHttpClientTransport
import io.modelcontextprotocol.kotlin.sdk.types.Implementation

import com.budgetbuddy.api.BudgetBuddyClient
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.app.ApiTest

/** Base of the tests with an assistant, that connects as the real ones. */
abstract class AssistantTest : ApiTest() {
    protected suspend fun ApplicationTestBuilder.assistant(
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

    protected suspend fun Client.ask(
        tool: String,
        vararg arguments: Pair<String, Any?>,
    ): JsonObject {
        val result = callTool(tool, mapOf(*arguments))
        assertTrue(result.isError != true, "$tool: ${result.content}")
        return result.structuredContent!!
    }

    protected suspend fun Client.errorOf(
        tool: String,
        vararg arguments: Pair<String, Any?>,
    ): String {
        val result = callTool(tool, mapOf(*arguments))
        assertEquals(true, result.isError)
        return result.structuredContent!!
            .getValue("code")
            .jsonPrimitive.content
    }

    protected suspend fun BudgetBuddyClient.setUp() {
        openAccount(NewAccountRequest("Bank", "bank", 10_000))
        createCategory(NewCategoryRequest("Food", "expense", "#1F5AA6"))
        createCategory(NewCategoryRequest("Home", "expense", "#1F5AA6"))
        createCategory(NewCategoryRequest("Pay", "income", "#1F5AA6"))
    }

    protected suspend fun Client.count(
        tool: String,
        list: String,
        vararg arguments: Pair<String, Any?>,
    ): Int = ask(tool, *arguments).getValue(list).jsonArray.size
}
