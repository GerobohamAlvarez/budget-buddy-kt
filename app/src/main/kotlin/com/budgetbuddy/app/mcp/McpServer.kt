package com.budgetbuddy.app.mcp

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode.Companion.Unauthorized
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.request.header
import io.ktor.server.request.path
import io.ktor.server.response.respond
import io.ktor.util.AttributeKey
import io.modelcontextprotocol.kotlin.sdk.server.Server
import io.modelcontextprotocol.kotlin.sdk.server.ServerOptions
import io.modelcontextprotocol.kotlin.sdk.server.mcpStatelessStreamableHttp
import io.modelcontextprotocol.kotlin.sdk.types.CallToolResult
import io.modelcontextprotocol.kotlin.sdk.types.Implementation
import io.modelcontextprotocol.kotlin.sdk.types.ServerCapabilities
import io.modelcontextprotocol.kotlin.sdk.types.TextContent
import io.modelcontextprotocol.kotlin.sdk.types.ToolAnnotations
import io.modelcontextprotocol.kotlin.sdk.types.ToolSchema
import org.slf4j.LoggerFactory

import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.ErrorCodes.UNAUTHORIZED
import com.budgetbuddy.api.ErrorDto
import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.http.ApiError
import com.budgetbuddy.app.mcp.tools.categorizeTransaction
import com.budgetbuddy.app.mcp.tools.categorizeTransactions
import com.budgetbuddy.app.mcp.tools.convertTransaction
import com.budgetbuddy.app.mcp.tools.createCategory
import com.budgetbuddy.app.mcp.tools.createRule
import com.budgetbuddy.app.mcp.tools.createTransfer
import com.budgetbuddy.app.mcp.tools.getBudgetStatus
import com.budgetbuddy.app.mcp.tools.getForecast
import com.budgetbuddy.app.mcp.tools.getHoldings
import com.budgetbuddy.app.mcp.tools.getMonthlySummary
import com.budgetbuddy.app.mcp.tools.getSpendingByCategory
import com.budgetbuddy.app.mcp.tools.listAccounts
import com.budgetbuddy.app.mcp.tools.listCategories
import com.budgetbuddy.app.mcp.tools.listRules
import com.budgetbuddy.app.mcp.tools.listTransactions
import com.budgetbuddy.app.mcp.tools.markRecurringPaid
import com.budgetbuddy.app.mcp.tools.recordExpense
import com.budgetbuddy.app.mcp.tools.recordIncome
import com.budgetbuddy.app.mcp.tools.setOpeningBalance
import com.budgetbuddy.app.mcp.tools.updateTransfer
import com.budgetbuddy.identity.application.port.AccessTokenRecord
import com.budgetbuddy.identity.application.query.VerifyAccessTokenQuery
import com.budgetbuddy.identity.events.AccessScope
import com.budgetbuddy.identity.events.TokenHash
import com.budgetbuddy.platform.security.PersonalTokens

val MCP_TOOLS: List<McpTool> =
    listOf(
        getMonthlySummary,
        getSpendingByCategory,
        getBudgetStatus,
        getForecast,
        getHoldings,
        listAccounts,
        listCategories,
        listTransactions,
        recordExpense,
        recordIncome,
        categorizeTransaction,
        markRecurringPaid,
        categorizeTransactions,
        convertTransaction,
        createTransfer,
        updateTransfer,
        createCategory,
        listRules,
        createRule,
        setOpeningBalance,
    )

private const val PATH = "/mcp"
private const val NO_TOKEN = "A personal access token is required"
private val ACCESS = AttributeKey<AccessTokenRecord>("mcp-access")
private val log = LoggerFactory.getLogger("mcp")

/** The MCP server in `/mcp`. It only accepts personal access tokens, never a session. */
fun Application.budgetBuddyMcp(backend: Backend) {
    intercept(ApplicationCallPipeline.Plugins) {
        if (call.request.path().trimEnd('/') != PATH) return@intercept
        val token =
            call.request
                .header(HttpHeaders.Authorization)
                ?.removePrefix("Bearer ")
                ?.trim()
        val access = token?.let { backend.queryBus.ask(VerifyAccessTokenQuery(TokenHash(PersonalTokens.hash(it)))) }
        if (access == null) {
            call.respond(Unauthorized, ErrorDto(UNAUTHORIZED, NO_TOKEN))
            finish()
        } else {
            call.attributes.put(ACCESS, access)
        }
    }
    mcpStatelessStreamableHttp(PATH, allowedHosts = backend.config.mcpAllowedHosts) {
        // Without it for an address that the router takes for this one, like `//mcp`, and the check above does not.
        mcpServer(backend, call.attributes.getOrNull(ACCESS) ?: throw ApiError(Unauthorized, UNAUTHORIZED, NO_TOKEN))
    }
}

private fun mcpServer(
    backend: Backend,
    access: AccessTokenRecord,
): Server {
    val server =
        Server(
            serverInfo = Implementation("budget-buddy", "1.0.0"),
            options = ServerOptions(ServerCapabilities(tools = ServerCapabilities.Tools(listChanged = false))),
        )
    MCP_TOOLS.filter { !it.writes || access.scope == AccessScope.READ_WRITE }.forEach { tool ->
        server.addTool(
            name = tool.name,
            description = tool.description,
            inputSchema =
                ToolSchema(
                    properties = JsonObject(tool.parameters.associate { it.name to it.schema() }),
                    required = tool.parameters.filter { it.required }.map { it.name },
                ),
            toolAnnotations = ToolAnnotations(readOnlyHint = !tool.writes, destructiveHint = false),
        ) { request -> call(backend, access, tool, request.arguments.orEmpty()) }
    }
    return server
}

private suspend fun call(
    backend: Backend,
    access: AccessTokenRecord,
    tool: McpTool,
    arguments: Map<String, JsonElement>,
): CallToolResult {
    val (result, errorCode) =
        try {
            tool.run(McpRequest(backend, access.userId, arguments)) to null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: ApiError) {
            failure(error.code, error.message.orEmpty()) to error.code
        } catch (error: Exception) {
            log.error("Tool {} failed, user={}", tool.name, access.userId.value, error)
            failure(ErrorCodes.INTERNAL, "Unexpected error") to ErrorCodes.INTERNAL
        }
    backend.mcpCalls.add(access.userId, access.name, tool.name, errorCode)
    return CallToolResult(
        listOf(TextContent(result.toString())),
        isError = errorCode != null,
        structuredContent = result,
    )
}

private fun failure(
    code: String,
    message: String,
): JsonObject =
    buildJsonObject {
        put("code", code)
        put("message", message)
    }
