package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.notFound
import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.baseCurrency
import com.budgetbuddy.app.mcp.categoryNamed
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.command.UpdateTransactionCommand
import com.budgetbuddy.ledger.application.query.FindTransactionQuery
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.getOrElse

val categorizeTransaction =
    McpTool(
        name = "categorize_transaction",
        description = "Moves a transaction to another category of the same kind, expense or income.",
        writes = true,
        parameters =
            listOf(
                McpParameter("transactionId", "Id of the transaction, from list_transactions.", required = true),
                McpParameter("category", "Name or id of the new category.", required = true),
            ),
    ) {
        val id = TransactionId(requiredText("transactionId"))
        val transaction = backend.queryBus.ask(FindTransactionQuery(userId, id)) ?: throw notFound("Transaction")
        val data =
            TransactionData(
                transaction.account.accountId,
                categoryNamed(requiredText("category"), transaction.category?.kind).categoryId,
                Money(transaction.amountMinor, baseCurrency()),
                transaction.date,
                transaction.description,
            )
        backend.commandBus.dispatch(UpdateTransactionCommand(id, userId, data)).getOrElse { throw it.toApiError() }
        done(id.value)
    }
