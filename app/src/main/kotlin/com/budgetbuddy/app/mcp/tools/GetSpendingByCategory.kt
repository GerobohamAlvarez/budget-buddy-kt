package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.monthlySummary
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.MONTH
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.list
import com.budgetbuddy.app.mcp.month

val getSpendingByCategory =
    McpTool(
        name = "get_spending_by_category",
        advises = true,
        description = "Expenses of a month by category, the largest first. $CENTS",
        parameters = listOf(MONTH),
    ) { list("spending", backend.monthlySummary(userId, month()).spending) }
