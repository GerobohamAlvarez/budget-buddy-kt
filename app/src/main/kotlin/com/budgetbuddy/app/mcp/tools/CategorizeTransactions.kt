package com.budgetbuddy.app.mcp.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import com.budgetbuddy.app.http.MAX_REASSIGNED
import com.budgetbuddy.app.http.invalidRequest
import com.budgetbuddy.app.http.notFound
import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.categoryNamed
import com.budgetbuddy.ledger.application.command.ReassignTransactionsCommand
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.query.FindTransactionQuery
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.sharedkernel.domain.getOrElse

val categorizeTransactions =
    McpTool(
        name = "categorize_transactions",
        description =
            "Moves up to $MAX_REASSIGNED transactions to another category of their kind: all of them, or none if one " +
                "cannot move. With dryRun it changes nothing and says what would change, to show it to the user first.",
        writes = true,
        parameters =
            listOf(
                McpParameter("transactionIds", "Their ids, from list_transactions.", "array", required = true),
                McpParameter("category", "Name or id of the new category.", required = true),
                McpParameter("dryRun", "Only says what would change.", "boolean"),
            ),
    ) {
        val ids = requiredTexts("transactionIds").distinct().map { TransactionId(it) }
        if (ids.size > MAX_REASSIGNED) throw invalidRequest("Up to $MAX_REASSIGNED transactions at a time")
        val transactions =
            ids.map {
                backend.queryBus.ask(FindTransactionQuery(userId, it)) ?: throw notFound("Transaction ${it.value}")
            }
        if (transactions.distinctBy { it.kind }.size > 1) throw TransactionError.WrongKind.toApiError()
        val category = categoryNamed(requiredText("category"), transactions.first().category?.kind)
        val moved = transactions.filter { it.category?.categoryId != category.categoryId }
        val dryRun = flag("dryRun")
        if (!dryRun) {
            backend.commandBus
                .dispatch(ReassignTransactionsCommand(ids.toSet(), userId, category.categoryId))
                .getOrElse { throw it.toApiError() }
        }
        buildJsonObject {
            put("dryRun", dryRun)
            put("category", category.name)
            put("count", moved.size)
            put("changes", JsonArray(moved.map(::change)))
        }
    }

private fun change(transaction: MovementView): JsonObject =
    buildJsonObject {
        put("id", transaction.id)
        put("date", transaction.date.toString())
        put("description", transaction.description)
        put("amountMinor", transaction.amountMinor)
        put("previousCategory", transaction.category?.name)
    }
