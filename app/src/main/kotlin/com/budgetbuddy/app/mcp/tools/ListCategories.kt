package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.parseEnum
import com.budgetbuddy.app.http.toDto
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.list
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.events.TransactionKind

val listCategories =
    McpTool(
        name = "list_categories",
        description = "Categories of the user with their id and kind, expense or income.",
        parameters = listOf(McpParameter("kind", "Only those of this kind.", options = listOf("expense", "income"))),
    ) {
        val kind = text("kind")?.let { parseEnum<TransactionKind>("kind", it) }
        list("categories", backend.queryBus.ask(ListCategoriesQuery(userId, kind)).map { it.toDto() })
    }
