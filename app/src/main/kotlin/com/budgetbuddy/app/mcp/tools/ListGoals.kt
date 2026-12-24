package com.budgetbuddy.app.mcp.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import com.budgetbuddy.app.http.savingsGoals
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asAmount

val listGoals =
    McpTool(
        name = "list_goals",
        advises = true,
        description =
            "What the user saves for: target, date, saved so far and what to save each month to be on time. " +
                "Amounts are whole units of the currency, with decimals.",
    ) {
        buildJsonObject {
            put(
                "goals",
                JsonArray(
                    backend.savingsGoals(userId).map {
                        buildJsonObject {
                            put("name", it.name)
                            put("target", it.targetMinor.asAmount())
                            put("by", it.dueOn)
                            put("saved", it.savedMinor.asAmount())
                            put("toSavePerMonth", it.monthlyMinor.asAmount())
                            put("status", it.status)
                        }
                    },
                ),
            )
        }
    }
