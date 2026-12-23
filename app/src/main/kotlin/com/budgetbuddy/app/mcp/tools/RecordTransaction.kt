package com.budgetbuddy.app.mcp.tools

import java.time.LocalDate

import com.budgetbuddy.app.http.parseDate
import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.accountNamed
import com.budgetbuddy.app.mcp.baseCurrency
import com.budgetbuddy.app.mcp.categoryNamed
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.ledger.application.command.RecordTransactionCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.getOrElse

val recordExpense = recorder("record_expense", "an expense", TransactionKind.EXPENSE)
val recordIncome = recorder("record_income", "an income", TransactionKind.INCOME)

private fun recorder(
    name: String,
    what: String,
    kind: TransactionKind,
) = McpTool(
    name = name,
    description = "Records $what in an account. $CENTS Use list_accounts and list_categories to know the names.",
    writes = true,
    parameters =
        listOf(
            McpParameter("amountMinor", "Positive amount in cents: 12.50 is 1250.", "integer", required = true),
            McpParameter("account", "Name or id of the account.", required = true),
            McpParameter("category", "Name or id of the category, of the right kind.", required = true),
            McpParameter("date", "Date as yyyy-MM-dd. Today if it is missing."),
            McpParameter("description", "What it was, up to 200 characters."),
        ),
) {
    val id = TransactionId()
    val data =
        TransactionData(
            accountNamed(requiredText("account")).accountId,
            categoryNamed(requiredText("category"), kind).categoryId,
            Money(requiredNumber("amountMinor"), baseCurrency()),
            text("date")?.let(::parseDate) ?: LocalDate.now(backend.clock),
            text("description").orEmpty(),
        )
    backend.commandBus.dispatch(RecordTransactionCommand(id, userId, data)).getOrElse { throw it.toApiError() }
    done(id.value)
}
