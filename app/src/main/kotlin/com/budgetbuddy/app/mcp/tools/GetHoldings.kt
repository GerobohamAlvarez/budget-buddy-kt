package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.funds
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.list

val getHoldings =
    McpTool(
        name = "get_holdings",
        description =
            "Investment funds of the user: units, what they cost (FIFO), value with the last known price and its " +
                "date, what is left of each purchase, orders, and what each sale gained. valueMinor is null without " +
                "any price. $CENTS",
    ) { list("funds", backend.funds(userId)) }
