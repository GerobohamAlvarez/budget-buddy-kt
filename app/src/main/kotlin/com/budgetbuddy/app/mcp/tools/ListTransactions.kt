package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.app.http.parseMonth
import com.budgetbuddy.app.http.toDto
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asObject
import com.budgetbuddy.app.mcp.categoryNamed
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.query.ListMovementsQuery

private const val MAX_ITEMS = 100

val listTransactions =
    McpTool(
        name = "list_transactions",
        description =
            "Transactions and transfers, newest first, up to $MAX_ITEMS. total, incomeMinor and expenseMinor " +
                "add up all that fit the filters. $CENTS",
        parameters =
            listOf(
                McpParameter("month", "Month as yyyy-MM. Every month if it is missing."),
                McpParameter("category", "Name or id of a category."),
                McpParameter("text", "Text to look for in the description."),
            ),
    ) {
        val filter =
            MovementFilter(
                month = text("month")?.let(::parseMonth),
                categoryId = text("category")?.let { categoryNamed(it).categoryId },
                text = text("text"),
            )
        val page = backend.queryBus.ask(ListMovementsQuery(userId, filter, MAX_ITEMS))
        asObject(TransactionPageDto(page.items.map { it.toDto() }, page.total, page.incomeMinor, page.expenseMinor))
    }
