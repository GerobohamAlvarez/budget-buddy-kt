package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.budgets
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.MONTH
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.list
import com.budgetbuddy.app.mcp.month

val getBudgetStatus =
    McpTool(
        name = "get_budget_status",
        description =
            "Monthly budgets by category with what is spent. level is on_track, warning (80 % or more) or exceeded. $CENTS",
        parameters = listOf(MONTH),
    ) { list("budgets", backend.budgets(userId, month())) }
