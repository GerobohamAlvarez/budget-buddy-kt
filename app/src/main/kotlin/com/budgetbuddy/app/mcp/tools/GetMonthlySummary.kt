package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.monthlySummary
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.MONTH
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asObject
import com.budgetbuddy.app.mcp.month

val getMonthlySummary =
    McpTool(
        name = "get_monthly_summary",
        description =
            "Income and expenses of a month, those of the month before, what is still pending of confirmation " +
                "(it does not count yet) and the expenses by category. $CENTS",
        parameters = listOf(MONTH),
    ) { asObject(backend.monthlySummary(userId, month())) }
