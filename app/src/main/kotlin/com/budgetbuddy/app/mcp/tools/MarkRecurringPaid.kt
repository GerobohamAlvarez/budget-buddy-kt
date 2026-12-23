package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.ledger.application.command.MarkTransactionPaidCommand
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.sharedkernel.domain.getOrElse

val markRecurringPaid =
    McpTool(
        name = "mark_recurring_paid",
        description =
            "Confirms a pending transaction of a recurring one: from now on it counts in balances and reports. " +
                "The pending ones have status pending in list_transactions.",
        writes = true,
        parameters = listOf(McpParameter("transactionId", "Id of the pending transaction.", required = true)),
    ) {
        val id = TransactionId(requiredText("transactionId"))
        backend.commandBus.dispatch(MarkTransactionPaidCommand(id, userId)).getOrElse { throw it.toApiError() }
        done(id.value)
    }
