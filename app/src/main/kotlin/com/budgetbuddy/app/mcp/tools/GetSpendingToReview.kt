package com.budgetbuddy.app.mcp.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import com.budgetbuddy.app.http.spendingToReview
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asAmount
import com.budgetbuddy.app.mcp.shortName

private const val MOST = 25

val getSpendingToReview =
    McpTool(
        name = "get_spending_to_review",
        advises = true,
        description =
            "Expenses of the last year that may not be needed, already found, up to $MOST and the dearest in a year " +
                "first. reason: repeated (every month, like a subscription or the rent), price_rise (it repeats and " +
                "costs more than before), fee (of a bank) or duplicated (maybe charged twice). They are only " +
                "suspicions: ask the user which ones they use. Amounts are whole units of the currency, with decimals.",
    ) {
        val items = backend.spendingToReview(userId).items
        buildJsonObject {
            put("found", items.size)
            put(
                "items",
                JsonArray(
                    items.take(MOST).map {
                        buildJsonObject {
                            put("reason", it.reason)
                            put("name", shortName(it.description))
                            put("category", it.category?.name)
                            put("amount", it.amountMinor.asAmount())
                            it.previousMinor?.let { before -> put("amountBefore", before.asAmount()) }
                            put("times", it.times)
                            put("last", it.lastOn)
                            put("inAYear", it.yearlyMinor.asAmount())
                        }
                    },
                ),
            )
        }
    }
