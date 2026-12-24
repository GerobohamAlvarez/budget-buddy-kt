package com.budgetbuddy.app.mcp.tools

import java.time.LocalDate

import com.budgetbuddy.app.http.notFound
import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.accountNamed
import com.budgetbuddy.app.mcp.baseCurrency
import com.budgetbuddy.app.mcp.date
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.ledger.application.command.RecordTransferCommand
import com.budgetbuddy.ledger.application.command.UpdateTransferCommand
import com.budgetbuddy.ledger.application.query.FindTransferQuery
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.getOrElse

val createTransfer =
    McpTool(
        name = "create_transfer",
        description =
            "Records money that moved between two accounts of the user: neither an expense nor an income. $CENTS " +
                "If it is already there as an expense or an income, use convert_transaction.",
        writes = true,
        parameters =
            listOf(
                McpParameter("amountMinor", "Positive amount in cents: 12.50 is 1250.", "integer", required = true),
                McpParameter("fromAccount", "Name or id of the account it leaves.", required = true),
                McpParameter("toAccount", "Name or id of the account it reaches.", required = true),
                McpParameter("date", "Date as yyyy-MM-dd. Today if it is missing."),
                McpParameter("description", "What it was, up to 200 characters."),
            ),
    ) {
        val id = TransferId()
        val details =
            TransferDetails(
                accountNamed(requiredText("fromAccount")).accountId,
                accountNamed(requiredText("toAccount")).accountId,
                Money(requiredNumber("amountMinor"), baseCurrency()),
                date("date") ?: LocalDate.now(backend.clock),
                text("description").orEmpty(),
            )
        backend.commandBus.dispatch(RecordTransferCommand(id, userId, details)).getOrElse { throw it.toApiError() }
        done(id.value)
    }

val updateTransfer =
    McpTool(
        name = "update_transfer",
        description = "Changes a transfer. What is missing stays as it was. $CENTS",
        writes = true,
        parameters =
            listOf(
                McpParameter("transferId", "Id of the transfer, from list_transactions.", required = true),
                McpParameter("amountMinor", "Positive amount in cents.", "integer"),
                McpParameter("fromAccount", "Name or id of the account it leaves."),
                McpParameter("toAccount", "Name or id of the account it reaches."),
                McpParameter("date", "Date as yyyy-MM-dd."),
                McpParameter("description", "What it was, up to 200 characters."),
            ),
    ) {
        val id = TransferId(requiredText("transferId"))
        val transfer = backend.queryBus.ask(FindTransferQuery(userId, id)) ?: throw notFound("Transfer")
        val details =
            TransferDetails(
                text("fromAccount")?.let { accountNamed(it).accountId } ?: transfer.account.accountId,
                text("toAccount")?.let { accountNamed(it).accountId } ?: checkNotNull(transfer.transferTo).accountId,
                Money(number("amountMinor") ?: transfer.amountMinor, baseCurrency()),
                date("date") ?: transfer.date,
                text("description") ?: transfer.description,
            )
        backend.commandBus.dispatch(UpdateTransferCommand(id, userId, details)).getOrElse { throw it.toApiError() }
        done(id.value)
    }
