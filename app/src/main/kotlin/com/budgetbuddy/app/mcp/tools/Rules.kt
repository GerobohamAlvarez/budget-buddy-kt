package com.budgetbuddy.app.mcp.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import com.budgetbuddy.app.http.toApiError
import com.budgetbuddy.app.mcp.McpParameter
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.categoryNamed
import com.budgetbuddy.ledger.application.command.ApplyRuleCommand
import com.budgetbuddy.ledger.application.command.CreateRuleCommand
import com.budgetbuddy.ledger.application.query.CountRuleMatchesQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListRulesQuery
import com.budgetbuddy.ledger.events.CategorizationRuleId
import com.budgetbuddy.sharedkernel.domain.getOrElse

val listRules =
    McpTool(
        name = "list_rules",
        description =
            "Rules that give a category to what is imported: the description contains the text, whatever its case. " +
                "If several fit, the one with the longest text wins.",
    ) {
        val names = backend.queryBus.ask(ListCategoriesQuery(userId)).associate { it.categoryId to it.name }
        val rules =
            backend.queryBus.ask(ListRulesQuery(userId)).map {
                buildJsonObject {
                    put("id", it.ruleId.value)
                    put("text", it.text)
                    put("category", names[it.categoryId])
                }
            }
        buildJsonObject { put("rules", JsonArray(rules)) }
    }

val createRule =
    McpTool(
        name = "create_rule",
        description =
            "Creates a rule for what is imported from now on. matches says how many transactions that are already " +
                "there have another category; they only change with applyToExisting.",
        writes = true,
        parameters =
            listOf(
                McpParameter("text", "What the description contains, 2 to 80 characters.", required = true),
                McpParameter("category", "Name or id of the category it gives.", required = true),
                McpParameter("applyToExisting", "Also moves the transactions that are already there.", "boolean"),
            ),
    ) {
        val id = CategorizationRuleId()
        val category = categoryNamed(requiredText("category")).categoryId
        val applies = flag("applyToExisting")
        backend.commandBus
            .dispatch(CreateRuleCommand(id, userId, requiredText("text"), category))
            .getOrElse { throw it.toApiError() }
        val matches = backend.queryBus.ask(CountRuleMatchesQuery(userId, id))
        if (applies) backend.commandBus.dispatch(ApplyRuleCommand(id, userId)).getOrElse { throw it.toApiError() }
        buildJsonObject {
            put("ok", true)
            put("id", id.value)
            put("matches", matches)
            put("applied", applies)
        }
    }
