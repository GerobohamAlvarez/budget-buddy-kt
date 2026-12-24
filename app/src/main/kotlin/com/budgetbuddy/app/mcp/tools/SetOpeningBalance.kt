package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.accountNamed
import com.budgetbuddy.app.mcp.baseCurrency
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.ledger.application.command.ChangeOpeningBalanceCommand
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.getOrElse

val setOpeningBalance =
    McpTool(
        name = "set_opening_balance",
        description =
            "Corrects what an account had before its first transaction. Its balance, and the net worth of every " +
                "month, move by the difference. list_accounts has the present one. $CENTS",
        writes = true,
        parameters =
            listOf(
                McpParameter("account", "Name or id of the account.", required = true),
                McpParameter("amountMinor", "Amount in cents, negative if money was owed.", "integer", required = true),
            ),
    ) {
        val id = accountNamed(requiredText("account")).accountId
        val opening = Money(requiredNumber("amountMinor"), baseCurrency())
        backend.commandBus
            .dispatch(
                ChangeOpeningBalanceCommand(id, userId, opening),
            ).getOrElse { throw it.toApiError() }
        done(id.value)
    }
