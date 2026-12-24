package com.budgetbuddy.app.mcp.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

import com.budgetbuddy.app.http.apiName
import com.budgetbuddy.app.http.financialOverview
import com.budgetbuddy.app.mcp.McpRequest
import com.budgetbuddy.app.mcp.McpTool
import com.budgetbuddy.app.mcp.asAmount
import com.budgetbuddy.app.mcp.baseCurrency
import com.budgetbuddy.identity.application.query.GetAboutUserQuery

val getFinancialOverview =
    McpTool(
        name = "get_financial_overview",
        advises = true,
        description =
            "Start here to give advice. An average month of the user: income, spending, saving, what repeats every " +
                "month and what each category costs; the money available, how many months it would last, and what is " +
                "invested. aboutUser is what the user says about their life, or null if they do not share it: then " +
                "ask instead of supposing. Amounts are whole units of the currency, with decimals.",
    ) {
        val overview = backend.financialOverview(userId)
        buildJsonObject {
            put("currency", baseCurrency().name)
            if (overview == null) {
                put("averageMonth", JsonNull)
            } else {
                put("averagedMonths", "${overview.from} to ${overview.to}")
                put(
                    "averageMonth",
                    buildJsonObject {
                        put("income", overview.incomeMinor.asAmount())
                        put("spending", overview.expenseMinor.asAmount())
                        put("saving", (overview.incomeMinor - overview.expenseMinor).asAmount())
                        put("repeatsEveryMonth", overview.repeatedMonthlyMinor.asAmount())
                    },
                )
                put(
                    "averageSpendingByCategory",
                    JsonArray(
                        overview.spending.map {
                            buildJsonObject {
                                put("category", it.category.name)
                                put("perMonth", it.amountMinor.asAmount())
                            }
                        },
                    ),
                )
                put("dearestMonth", overview.dearest.month)
                put("dearestMonthSpending", overview.dearest.expenseMinor.asAmount())
                put("available", overview.availableMinor.asAmount())
                put("monthsAvailableWouldLast", overview.cushionTenths?.let { JsonPrimitive(it / TENTHS) } ?: JsonNull)
                put("invested", overview.investedMinor.asAmount())
            }
            put("aboutUser", aboutUser() ?: JsonNull)
        }
    }

private const val TENTHS = 10.0
private const val HUNDREDTHS = 100.0

/** Null unless the user shares it. */
private suspend fun McpRequest.aboutUser(): JsonObject? {
    val about = backend.queryBus.ask(GetAboutUserQuery(userId))?.takeIf { it.shared } ?: return null
    return buildJsonObject {
        said("peopleAtHome", about.people?.let(::JsonPrimitive))
        said("dependents", about.dependents?.let(::JsonPrimitive))
        said("housing", about.housing?.let { JsonPrimitive(it.apiName) })
        said("work", about.work?.let { JsonPrimitive(it.apiName) })
        said("debt", about.debtMinor?.asAmount())
        said("debtPaymentPerMonth", about.debtMonthlyMinor?.asAmount())
        said("debtInterestPercent", about.debtInterest?.let { JsonPrimitive(it / HUNDREDTHS) })
        said("monthsOfExpensesTheyWantPutBy", about.cushionMonths?.let(::JsonPrimitive))
        said("note", about.note.takeIf { it.isNotEmpty() }?.let(::JsonPrimitive))
    }
}

private fun JsonObjectBuilder.said(
    name: String,
    value: JsonPrimitive?,
) {
    if (value != null) put(name, value)
}
