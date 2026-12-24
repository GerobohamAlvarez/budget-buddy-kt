package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.invalidRequest
import com.budgetbuddy.app.http.parseEnum
import com.budgetbuddy.app.http.parseMonth
import com.budgetbuddy.app.http.toDto
import com.budgetbuddy.app.mcp.CENTS
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.accountNamed
import com.budgetbuddy.app.mcp.asObject
import com.budgetbuddy.app.mcp.categoryNamed
import com.budgetbuddy.app.mcp.date
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.query.ListMovementsQuery

private const val MAX_ITEMS = 100

val listTransactions =
    McpTool(
        name = "list_transactions",
        description =
            "Transactions and transfers, newest first, up to $MAX_ITEMS at a time: with more, ask again " +
                "with offset. total, incomeMinor and expenseMinor " +
                "add up all that fit the filters. $CENTS",
        parameters =
            listOf(
                McpParameter("month", "Month as yyyy-MM. Every month if it is missing."),
                McpParameter("category", "Name or id of a category."),
                McpParameter("text", "Text to look for in the description."),
                McpParameter("account", "Name or id of an account; for a transfer, either of its two."),
                McpParameter("kind", "Only those of this kind.", options = listOf("expense", "income", "transfer")),
                McpParameter("from", "First day, as yyyy-MM-dd."),
                McpParameter("to", "Last day, as yyyy-MM-dd."),
                McpParameter("limit", "How many, 1 to $MAX_ITEMS. $MAX_ITEMS if it is missing.", "integer"),
                McpParameter("offset", "How many of the newest to leave out. 0 if it is missing.", "integer"),
            ),
    ) {
        val filter =
            MovementFilter(
                month = text("month")?.let(::parseMonth),
                categoryId = text("category")?.let { categoryNamed(it).categoryId },
                text = text("text"),
                accountId = text("account")?.let { accountNamed(it).accountId },
                kind = text("kind")?.let { parseEnum<MovementKind>("kind", it) },
                from = date("from"),
                to = date("to"),
            )
        val limit = number("limit") ?: MAX_ITEMS.toLong()
        val offset = number("offset") ?: 0
        if (limit !in 1..MAX_ITEMS) throw invalidRequest("limit goes from 1 to $MAX_ITEMS")
        if (offset !in 0..Int.MAX_VALUE) throw invalidRequest("offset cannot be negative")
        val page = backend.queryBus.ask(ListMovementsQuery(userId, filter, limit.toInt(), offset.toInt()))
        asObject(page.toDto())
    }
