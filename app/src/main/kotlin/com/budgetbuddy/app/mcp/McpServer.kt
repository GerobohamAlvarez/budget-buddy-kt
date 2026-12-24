package com.budgetbuddy.app.mcp

import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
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
import com.budgetbuddy.app.mcp.tools.getFinancialOverview
import com.budgetbuddy.app.mcp.tools.getForecast
import com.budgetbuddy.app.mcp.tools.getHoldings
import com.budgetbuddy.app.mcp.tools.getMonthlySummary
import com.budgetbuddy.app.mcp.tools.getSpendingByCategory
import com.budgetbuddy.app.mcp.tools.getSpendingToReview
import com.budgetbuddy.app.mcp.tools.listAccounts
import com.budgetbuddy.app.mcp.tools.listCategories
import com.budgetbuddy.app.mcp.tools.listGoals
import com.budgetbuddy.app.mcp.tools.listRecurring
import com.budgetbuddy.app.mcp.tools.listRules
import com.budgetbuddy.app.mcp.tools.listTransactions
import com.budgetbuddy.app.mcp.tools.markRecurringPaid
import com.budgetbuddy.app.mcp.tools.proposeAboutUser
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
        getFinancialOverview,
        getSpendingToReview,
        listGoals,
        listRecurring,
        proposeAboutUser,
    )

/** The tools a token with this scope can use. */
internal val AccessScope.tools: List<McpTool>
    get() =
        when (this) {
            AccessScope.ADVICE -> MCP_TOOLS.filter { it.advises && !it.writes }
            AccessScope.READ -> MCP_TOOLS.filter { !it.writes }
            AccessScope.PROPOSE, AccessScope.READ_WRITE -> MCP_TOOLS
        }

private fun McpTool.proposes(scope: AccessScope) = writes && (alwaysProposes || scope != AccessScope.READ_WRITE)

private const val PROPOSES =
    " It changes nothing yet: it leaves a proposal, and the user approves it or not in the app. Say so."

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
            instructions = INSTRUCTIONS,
        )
    access.scope.tools.forEach { tool ->
        server.addTool(
            name = tool.name,
            description = tool.description + if (tool.proposes(access.scope)) PROPOSES else "",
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
            val answer =
                if (tool.proposes(access.scope)) {
                    propose(backend, access, tool, arguments)
                } else {
                    tool.run(McpRequest(backend, access.userId, arguments))
                }
            JsonObject(mapOf("dataNotice" to JsonPrimitive(DATA_NOTICE)) + answer.cleaned() as JsonObject) to null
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

/** Tries the change and undoes it, so the assistant knows at once if it is wrong, and leaves it for the user. */
private suspend fun propose(
    backend: Backend,
    access: AccessTokenRecord,
    tool: McpTool,
    arguments: Map<String, JsonElement>,
): JsonObject {
    // The user sees all of them, so one that the tool does not have is not kept.
    val names = tool.parameters.map { it.name }.toSet()
    val known = JsonObject(arguments.filter { it.key in names && it.value !is JsonNull })
    val request = McpRequest(backend, access.userId, known)
    val answer = backend.mcpProposals.tryOut { tool.run(request) }
    if (DRY_RUN in names && request.flag(DRY_RUN)) return answer
    val id = backend.mcpProposals.add(access, tool.name, known)
    return buildJsonObject {
        put("proposed", true)
        put("proposalId", id)
        put("message", "Nothing has changed yet: the user has to approve it in Budget Buddy, Profile, Assistants.")
    }
}

private const val DRY_RUN = "dryRun"

private fun failure(
    code: String,
    message: String,
): JsonObject =
    buildJsonObject {
        put("code", code)
        put("message", message)
    }
