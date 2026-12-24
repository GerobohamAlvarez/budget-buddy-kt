package com.budgetbuddy.app.mcp.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import com.budgetbuddy.app.http.apiName
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asAmount
import com.budgetbuddy.app.mcp.shortName
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListRecurrencesQuery

val listRecurring =
    McpTool(
        name = "list_recurring",
        advises = true,
        description =
            "The expenses and incomes that the user has scheduled: how often and when is the next one. What repeats " +
                "without being scheduled is in get_spending_to_review. Amounts are whole units of the currency, with " +
                "decimals.",
    ) {
        val categories = backend.queryBus.ask(ListCategoriesQuery(userId)).associateBy { it.categoryId }
        buildJsonObject {
            put(
                "recurring",
                JsonArray(
                    backend.queryBus.ask(ListRecurrencesQuery(userId)).map {
                        buildJsonObject {
                            put("name", shortName(it.details.description))
                            put("kind", it.details.kind.apiName)
                            put("category", categories[it.details.categoryId]?.name)
                            put(
                                "amount",
                                it.details.amount.amountMinor
                                    .asAmount(),
                            )
                            put("frequency", it.details.frequency.apiName)
                            put("next", it.nextDate?.toString())
                        }
                    },
                ),
            )
        }
    }
