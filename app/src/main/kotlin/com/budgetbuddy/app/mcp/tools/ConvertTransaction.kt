package com.budgetbuddy.app.mcp.tools

import kotlinx.serialization.json.JsonObject

import com.budgetbuddy.app.http.invalidRequest
import com.budgetbuddy.app.http.notFound
import com.budgetbuddy.app.http.parseEnum
import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpRequest
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.accountNamed
import com.budgetbuddy.app.mcp.baseCurrency
import com.budgetbuddy.app.mcp.categoryNamed
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.ledger.application.command.ConvertTransactionCommand
import com.budgetbuddy.ledger.application.command.ConvertTransferCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.query.FindTransactionQuery
import com.budgetbuddy.ledger.application.query.FindTransferQuery
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.getOrElse

val convertTransaction =
    McpTool(
        name = "convert_transaction",
        description =
            "Converts an expense or an income to a transfer, or a transfer to an expense or an income, with its " +
                "amount, date and description. The result has another id. To move an expense or an income to " +
                "another category, use categorize_transaction.",
        writes = true,
        parameters =
            listOf(
                McpParameter("id", "Id of the transaction or transfer, from list_transactions.", required = true),
                McpParameter(
                    "to",
                    "What it is.",
                    required = true,
                    options = listOf("transfer", "expense", "income"),
                ),
                McpParameter("otherAccount", "To a transfer: where an expense went, or where an income came from."),
                McpParameter("category", "To an expense or an income: name or id of its category."),
            ),
    ) {
        val id = requiredText("id")
        val transaction = backend.queryBus.ask(FindTransactionQuery(userId, TransactionId(id)))
        val transfer = backend.queryBus.ask(FindTransferQuery(userId, TransferId(id)))
        val transfers = requiredText("to") == "transfer"
        when {
            transaction != null && transfers -> {
                toTransfer(transaction)
            }

            transfer != null && !transfers -> {
                toTransaction(transfer, parseEnum("to", requiredText("to")))
            }

            transaction == null && transfer == null -> {
                throw notFound("Transaction")
            }

            else -> {
                throw invalidRequest(if (transfers) "It is already a transfer" else "It is not a transfer")
            }
        }
    }

private suspend fun McpRequest.toTransfer(transaction: MovementView): JsonObject {
    val id = TransferId()
    val own = transaction.account.accountId
    val other = accountNamed(requiredText("otherAccount")).accountId
    val sends = transaction.kind == MovementKind.EXPENSE
    val details =
        TransferDetails(
            if (sends) own else other,
            if (sends) other else own,
            Money(transaction.amountMinor, baseCurrency()),
            transaction.date,
            transaction.description,
        )
    backend.commandBus
        .dispatch(ConvertTransactionCommand(TransactionId(transaction.id), userId, id, details))
        .getOrElse { throw it.toApiError() }
    return done(id.value)
}

/** An expense is of the account that the money left; an income, of the one it reached. */
private suspend fun McpRequest.toTransaction(
    transfer: MovementView,
    kind: TransactionKind,
): JsonObject {
    val id = TransactionId()
    val account = if (kind == TransactionKind.EXPENSE) transfer.account else checkNotNull(transfer.transferTo)
    val data =
        TransactionData(
            account.accountId,
            categoryNamed(requiredText("category"), kind).categoryId,
            Money(transfer.amountMinor, baseCurrency()),
            transfer.date,
            transfer.description,
        )
    backend.commandBus
        .dispatch(ConvertTransferCommand(TransferId(transfer.id), userId, id, data))
        .getOrElse { throw it.toApiError() }
    return done(id.value)
}
