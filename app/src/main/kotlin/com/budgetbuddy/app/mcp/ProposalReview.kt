package com.budgetbuddy.app.mcp

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

import com.budgetbuddy.api.ProposalDetailDto
import com.budgetbuddy.api.ProposalDto
import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.http.notFound
import com.budgetbuddy.app.http.toDto
import com.budgetbuddy.ledger.application.query.FindTransactionQuery
import com.budgetbuddy.ledger.application.query.FindTransferQuery
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.UserId

/** The arguments that name movements. */
private val MOVEMENTS = setOf("transactionId", "transactionIds", "transferId", "id")

/** What waits for the user, with all that would change: never in the words of the assistant. */
internal suspend fun Backend.proposals(userId: UserId): List<ProposalDto> {
    val waiting = mcpProposals.of(userId)
    if (waiting.isEmpty()) return emptyList()
    val names =
        queryBus.ask(ListAccountsQuery(userId)).associate { it.accountId.value to it.name } +
            queryBus.ask(ListCategoriesQuery(userId)).associate { it.categoryId.value to it.name }
    return waiting.map { proposal ->
        val (movements, others) = proposal.arguments.entries.partition { it.key in MOVEMENTS }
        ProposalDto(
            proposal.id,
            proposal.tokenName,
            proposal.tool,
            proposal.proposedAt.toString(),
            others.map { (name, value) ->
                ProposalDetailDto(name, value.texts().joinToString { cleaned(names[it] ?: it) })
            },
            movements.flatMap { it.value.texts() }.mapNotNull { movement(userId, it)?.toDto() },
        )
    }
}

private suspend fun Backend.movement(
    userId: UserId,
    id: String,
) = queryBus.ask(FindTransactionQuery(userId, TransactionId(id)))
    ?: queryBus.ask(FindTransferQuery(userId, TransferId(id)))

/** Makes the change and removes the proposal, or none of both. */
internal suspend fun Backend.approveProposal(
    userId: UserId,
    id: String,
) {
    mcpProposals.atOnce {
        val proposal = mcpProposals.take(userId, id) ?: throw notFound("Proposal")
        val tool = MCP_TOOLS.firstOrNull { it.name == proposal.tool } ?: throw notFound("Tool")
        tool.run(McpRequest(this, userId, proposal.arguments))
    }
}

private fun JsonElement.texts(): List<String> =
    when (this) {
        is JsonArray -> flatMap { it.texts() }
        is JsonPrimitive -> listOfNotNull(contentOrNull)
        else -> listOf(toString())
    }
