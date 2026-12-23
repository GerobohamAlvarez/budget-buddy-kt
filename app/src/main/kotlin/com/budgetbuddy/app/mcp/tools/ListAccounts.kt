package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.toDto
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.list
import com.budgetbuddy.ledger.application.query.ListAccountsQuery

val listAccounts =
    McpTool(
        name = "list_accounts",
        description = "Accounts of the user with their id and balance. An archived one takes no transactions. $CENTS",
    ) { list("accounts", backend.queryBus.ask(ListAccountsQuery(userId)).map { it.toDto() }) }
