package com.budgetbuddy.app.mcp.tools

import com.budgetbuddy.app.http.apiName
import com.budgetbuddy.app.http.parseEnum
import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.done
import com.budgetbuddy.ledger.application.command.CreateCategoryCommand
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.getOrElse

private const val GREY = "#6B7280"

val createCategory =
    McpTool(
        name = "create_category",
        description =
            "Creates a category of expenses or of incomes. See list_categories first: names are not repeated.",
        writes = true,
        parameters =
            listOf(
                McpParameter("name", "Its name, up to 80 characters.", required = true),
                McpParameter("kind", "What it is for.", required = true, options = listOf("expense", "income")),
                McpParameter("color", "Colour as #RRGGBB. Grey if it is missing."),
                McpParameter("icon", "What its icon stands for.", options = CategoryIcon.entries.map { it.apiName }),
            ),
    ) {
        val id = CategoryId()
        val kind = parseEnum<TransactionKind>("kind", requiredText("kind"))
        val icon = text("icon")?.let { parseEnum<CategoryIcon>("icon", it) } ?: CategoryIcon.OTHER
        backend.commandBus
            .dispatch(CreateCategoryCommand(id, userId, requiredText("name"), kind, text("color") ?: GREY, icon))
            .getOrElse { throw it.toApiError() }
        done(id.value)
    }
