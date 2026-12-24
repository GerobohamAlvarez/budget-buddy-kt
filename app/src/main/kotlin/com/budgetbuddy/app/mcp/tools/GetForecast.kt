package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.forecast
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asObject

val getForecast =
    McpTool(
        name = "get_forecast",
        description =
            "Expected balance of all the accounts, plus what the funds cost, at the end of the year (of the next " +
                "one in December): a straight line over the last 12 month-end balances. forecast is null with less " +
                "than three closed months. $CENTS",
    ) { asObject(backend.forecast(userId)) }
