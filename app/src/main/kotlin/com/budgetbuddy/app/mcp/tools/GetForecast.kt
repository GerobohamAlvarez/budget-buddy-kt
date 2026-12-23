package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.api.ForecastResponse
import com.budgetbuddy.app.http.toDto
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asObject
import com.budgetbuddy.reporting.application.query.GetYearEndForecastQuery

val getForecast =
    McpTool(
        name = "get_forecast",
        description =
            "Expected balance of all the accounts at the end of the year (of the next one in December): " +
                "a straight line over the last 12 month-end balances. forecast is null with less than three closed months. $CENTS",
    ) { asObject(ForecastResponse(backend.queryBus.ask(GetYearEndForecastQuery(userId))?.toDto())) }
