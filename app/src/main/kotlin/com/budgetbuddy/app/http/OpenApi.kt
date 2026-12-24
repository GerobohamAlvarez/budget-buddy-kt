package com.budgetbuddy.app.http

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlinx.serialization.serializer

import io.ktor.http.HttpMethod

import com.budgetbuddy.api.AboutUserDto
import com.budgetbuddy.api.AccessTokenDto
import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.BudgetRequest
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ColorRequest
import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.ErrorDto
import com.budgetbuddy.api.EvolutionMonthDto
import com.budgetbuddy.api.FinancialOverviewResponse
import com.budgetbuddy.api.ForecastResponse
import com.budgetbuddy.api.FundRequest
import com.budgetbuddy.api.HealthDto
import com.budgetbuddy.api.IconRequest
import com.budgetbuddy.api.ImportRequest
import com.budgetbuddy.api.IssuedTokenDto
import com.budgetbuddy.api.LoadPricesRequest
import com.budgetbuddy.api.LoginRequest
import com.budgetbuddy.api.McpCallDto
import com.budgetbuddy.api.MonthComparisonDto
import com.budgetbuddy.api.MonthlySummaryDto
import com.budgetbuddy.api.NameRequest
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.NewTokenRequest
import com.budgetbuddy.api.OpeningBalanceRequest
import com.budgetbuddy.api.OrderRequest
import com.budgetbuddy.api.PasswordRequest
import com.budgetbuddy.api.PeriodReportDto
import com.budgetbuddy.api.PortfolioDto
import com.budgetbuddy.api.PreferencesDto
import com.budgetbuddy.api.PriceDto
import com.budgetbuddy.api.PricesFileRequest
import com.budgetbuddy.api.PricesPreviewDto
import com.budgetbuddy.api.ProfileDto
import com.budgetbuddy.api.ProposalDto
import com.budgetbuddy.api.ReassignRequest
import com.budgetbuddy.api.RecurrenceDto
import com.budgetbuddy.api.RecurrenceRequest
import com.budgetbuddy.api.RegisterRequest
import com.budgetbuddy.api.RuleCategoryRequest
import com.budgetbuddy.api.RuleDto
import com.budgetbuddy.api.RuleMatchesDto
import com.budgetbuddy.api.RuleRequest
import com.budgetbuddy.api.SavingsGoalDto
import com.budgetbuddy.api.SavingsGoalRequest
import com.budgetbuddy.api.SessionDto
import com.budgetbuddy.api.SpendingReviewDto
import com.budgetbuddy.api.SplitDto
import com.budgetbuddy.api.SplitRequest
import com.budgetbuddy.api.StatementPreviewDto
import com.budgetbuddy.api.StatementRequest
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.api.TransferRequest
import com.budgetbuddy.api.UpdateProfileRequest

/** An endpoint of the API for its OpenAPI document. [path] starts after `/api`. */
private class Endpoint(
    val method: HttpMethod,
    val path: String,
    val summary: String,
    val request: SerialDescriptor? = null,
    val response: SerialDescriptor? = null,
    val query: List<String> = emptyList(),
    val isPublic: Boolean = false,
    val contentType: String = "application/json",
) {
    val status: String
        get() =
            when {
                response?.serialName in created -> "201"
                response == null -> "204"
                else -> "200"
            }

    private companion object {
        val created = listOf(schema<CreatedDto>(), schema<IssuedTokenDto>(), schema<SplitDto>()).map { it.serialName }
    }
}

private inline fun <reified T> schema(): SerialDescriptor = serializer<T>().descriptor

private inline fun <reified T> listOfSchema(): SerialDescriptor = ListSerializer(serializer<T>()).descriptor

private val FILTERS = listOf("month", "account", "category", "kind", "text", "status", "origin", "from", "to")
private val MONTH = listOf("month")

private val endpoints =
    with(HttpMethod) {
        listOf(
            Endpoint(Get, "/health", "Whether the server works", response = schema<HealthDto>(), isPublic = true),
            Endpoint(
                Post,
                "/auth/register",
                "Creates a user and signs in",
                schema<RegisterRequest>(),
                schema<SessionDto>(),
                isPublic = true,
            ),
            Endpoint(Post, "/auth/login", "Signs in", schema<LoginRequest>(), schema<SessionDto>(), isPublic = true),
            Endpoint(Get, "/me", "The user of the session", response = schema<ProfileDto>()),
            Endpoint(Put, "/me/profile", "Changes the name", schema<UpdateProfileRequest>()),
            Endpoint(Put, "/me/preferences", "Changes the preferences", schema<PreferencesDto>()),
            Endpoint(
                Put,
                "/me/password",
                "Changes the password and ends the other sessions",
                schema<PasswordRequest>(),
                schema<SessionDto>(),
            ),
            Endpoint(Post, "/me/session", "Replaces the session token by a newer one", response = schema<SessionDto>()),
            Endpoint(Get, "/me/tokens", "Personal access tokens", response = listOfSchema<AccessTokenDto>()),
            Endpoint(
                Post,
                "/me/tokens",
                "Issues a token, shown only this time",
                schema<NewTokenRequest>(),
                schema<IssuedTokenDto>(),
            ),
            Endpoint(Delete, "/me/tokens", "Revokes every token"),
            Endpoint(Delete, "/me/tokens/{id}", "Revokes a token"),
            Endpoint(
                Get,
                "/me/about",
                "What the user says about their life",
                response = schema<AboutUserDto>(),
            ),
            Endpoint(Put, "/me/about", "Changes what the user says about their life", schema<AboutUserDto>()),
            Endpoint(
                Get,
                "/me/proposals",
                "Changes of assistants that wait for the user",
                response = listOfSchema<ProposalDto>(),
            ),
            Endpoint(Post, "/me/proposals/{id}/approve", "Makes the change of a proposal"),
            Endpoint(Delete, "/me/proposals/{id}", "Discards a proposal"),
            Endpoint(Get, "/me/mcp-calls", "Last calls of assistants", response = listOfSchema<McpCallDto>()),
            Endpoint(Get, "/accounts", "Accounts with their balance", response = listOfSchema<AccountDto>()),
            Endpoint(Post, "/accounts", "Opens an account", schema<NewAccountRequest>(), schema<CreatedDto>()),
            Endpoint(Put, "/accounts/{id}/name", "Renames an account", schema<NameRequest>()),
            Endpoint(
                Put,
                "/accounts/{id}/opening-balance",
                "Corrects what an account had before its first transaction",
                schema<OpeningBalanceRequest>(),
            ),
            Endpoint(Post, "/accounts/{id}/archive", "Archives an account with a zero balance"),
            Endpoint(Post, "/accounts/{id}/restore", "Restores an archived account"),
            Endpoint(Get, "/categories", "Categories", response = listOfSchema<CategoryDto>(), query = listOf("kind")),
            Endpoint(Post, "/categories", "Creates a category", schema<NewCategoryRequest>(), schema<CreatedDto>()),
            Endpoint(Put, "/categories/{id}/name", "Renames a category", schema<NameRequest>()),
            Endpoint(Put, "/categories/{id}/color", "Changes the colour of a category", schema<ColorRequest>()),
            Endpoint(Put, "/categories/{id}/icon", "Changes the icon of a category", schema<IconRequest>()),
            Endpoint(
                Delete,
                "/categories/{id}",
                "Deletes a category and moves what it has to the replacement",
                query = listOf("replacement"),
            ),
            Endpoint(
                Get,
                "/transactions",
                "Transactions and transfers, newest first",
                response = schema<TransactionPageDto>(),
                query = FILTERS + listOf("limit", "offset"),
            ),
            Endpoint(
                Get,
                "/transactions/export",
                "The same list, whole, as CSV",
                response = schema<String>(),
                query = FILTERS,
                contentType = "text/csv",
            ),
            Endpoint(
                Post,
                "/transactions",
                "Records an expense or an income",
                schema<TransactionRequest>(),
                schema<CreatedDto>(),
            ),
            Endpoint(
                Post,
                "/transactions/split",
                "Records a purchase divided between categories",
                schema<SplitRequest>(),
                schema<SplitDto>(),
            ),
            Endpoint(
                Post,
                "/transactions/{id}/split",
                "Divides a transaction, which stays as the first part",
                schema<SplitRequest>(),
                schema<SplitDto>(),
            ),
            Endpoint(
                Post,
                "/transactions/category",
                "Moves several transactions to a category",
                schema<ReassignRequest>(),
            ),
            Endpoint(Put, "/transactions/{id}", "Changes a transaction", schema<TransactionRequest>()),
            Endpoint(Delete, "/transactions/{id}", "Deletes a transaction"),
            Endpoint(Post, "/transactions/{id}/pay", "Confirms a pending transaction"),
            Endpoint(Post, "/transactions/{id}/skip", "Skips a pending transaction"),
            Endpoint(Post, "/transactions/{id}/restore", "Undoes that a transaction was deleted or skipped"),
            Endpoint(Post, "/transactions/{id}/reopen", "Undoes the confirmation of a transaction"),
            Endpoint(Post, "/transfers", "Records a transfer", schema<TransferRequest>(), schema<CreatedDto>()),
            Endpoint(Put, "/transfers/{id}", "Changes a transfer", schema<TransferRequest>()),
            Endpoint(Delete, "/transfers/{id}", "Deletes a transfer"),
            Endpoint(Post, "/transfers/{id}/restore", "Undoes that a transfer was deleted"),
            Endpoint(
                Post,
                "/transactions/{id}/transfer",
                "Converts a transaction to a transfer, with another id",
                schema<TransferRequest>(),
                schema<CreatedDto>(),
            ),
            Endpoint(
                Post,
                "/transfers/{id}/transaction",
                "Converts a transfer to a transaction, with another id",
                schema<TransactionRequest>(),
                schema<CreatedDto>(),
            ),
            Endpoint(Get, "/recurrences", "Recurring transactions", response = listOfSchema<RecurrenceDto>()),
            Endpoint(
                Post,
                "/recurrences",
                "Creates a recurring transaction",
                schema<RecurrenceRequest>(),
                schema<CreatedDto>(),
            ),
            Endpoint(Post, "/recurrences/generate", "Generates now what the daily job would"),
            Endpoint(Put, "/recurrences/{id}", "Changes the dates to come", schema<RecurrenceRequest>()),
            Endpoint(Delete, "/recurrences/{id}", "Stops a recurring transaction"),
            Endpoint(
                Get,
                "/budgets",
                "Budgets of a month with what is spent",
                response = listOfSchema<BudgetDto>(),
                query = MONTH,
            ),
            Endpoint(Put, "/budgets/{id}", "Sets the budget of a category from this month on", schema<BudgetRequest>()),
            Endpoint(Delete, "/budgets/{id}", "Removes the budget of a category from this month on"),
            Endpoint(
                Get,
                "/goals",
                "Savings goals with what to save each month",
                response = listOfSchema<SavingsGoalDto>(),
            ),
            Endpoint(Post, "/goals", "Creates a savings goal", schema<SavingsGoalRequest>(), schema<CreatedDto>()),
            Endpoint(Put, "/goals/{id}", "Changes a savings goal", schema<SavingsGoalRequest>()),
            Endpoint(Post, "/goals/{id}/complete", "Completes a savings goal, reached or not"),
            Endpoint(Post, "/goals/{id}/reopen", "Goes on with a completed savings goal"),
            Endpoint(Delete, "/goals/{id}", "Deletes a savings goal"),
            Endpoint(Get, "/funds", "Funds with their orders and their value", response = schema<PortfolioDto>()),
            Endpoint(Post, "/funds", "Creates a fund", schema<FundRequest>(), schema<CreatedDto>()),
            Endpoint(Put, "/funds/{id}", "Changes a fund", schema<FundRequest>()),
            Endpoint(
                Post,
                "/funds/{id}/orders",
                "Records a settled order",
                schema<OrderRequest>(),
                schema<CreatedDto>(),
            ),
            Endpoint(Put, "/funds/{id}/orders/{orderId}", "Corrects an order", schema<OrderRequest>()),
            Endpoint(Delete, "/funds/{id}/orders/{orderId}", "Deletes an order"),
            Endpoint(Get, "/funds/{id}/prices", "Prices of a fund", response = listOfSchema<PriceDto>()),
            Endpoint(Post, "/funds/{id}/prices", "Adds or changes the price of a day", schema<PriceDto>()),
            Endpoint(Delete, "/funds/{id}/prices/{date}", "Deletes the price of a day"),
            Endpoint(
                Post,
                "/prices/preview",
                "Reads a file with prices without loading it",
                schema<PricesFileRequest>(),
                schema<PricesPreviewDto>(),
            ),
            Endpoint(Post, "/prices", "Loads prices of one or more funds", schema<LoadPricesRequest>()),
            Endpoint(
                Get,
                "/reports/summary",
                "Summary of a month",
                response = schema<MonthlySummaryDto>(),
                query = MONTH,
            ),
            Endpoint(
                Get,
                "/reports/evolution",
                "The 12 months that end in the given one",
                response = listOfSchema<EvolutionMonthDto>(),
                query = MONTH,
            ),
            Endpoint(
                Get,
                "/reports/comparison",
                "What was spent in each category against its average",
                response = schema<MonthComparisonDto>(),
                query = MONTH,
            ),
            Endpoint(
                Get,
                "/reports/period",
                "What happened between two days, against what happened between other two",
                response = schema<PeriodReportDto>(),
                query = listOf("from", "to", "againstFrom", "againstTo"),
            ),
            Endpoint(
                Get,
                "/reports/overview",
                "What a usual month is like",
                response = schema<FinancialOverviewResponse>(),
            ),
            Endpoint(
                Get,
                "/reports/to-review",
                "Expenses that are worth a look",
                response = schema<SpendingReviewDto>(),
            ),
            Endpoint(Get, "/reports/forecast", "Balance expected in December", response = schema<ForecastResponse>()),
            Endpoint(Get, "/rules", "Categorization rules", response = listOfSchema<RuleDto>()),
            Endpoint(Post, "/rules", "Creates a rule", schema<RuleRequest>(), schema<CreatedDto>()),
            Endpoint(
                Get,
                "/rules/{id}/matches",
                "How many stored transactions the rule would change",
                response = schema<RuleMatchesDto>(),
            ),
            Endpoint(Put, "/rules/{id}/category", "Changes the category of a rule", schema<RuleCategoryRequest>()),
            Endpoint(Post, "/rules/{id}/apply", "Applies the rule to the stored transactions"),
            Endpoint(Delete, "/rules/{id}", "Deletes a rule"),
            Endpoint(
                Post,
                "/imports/preview",
                "Reads a bank statement without importing it",
                schema<StatementRequest>(),
                schema<StatementPreviewDto>(),
            ),
            Endpoint(Post, "/imports", "Imports the rows of a statement", schema<ImportRequest>()),
            Endpoint(Get, "/openapi.json", "This document", response = schema<JsonObject>(), isPublic = true),
        )
    }

/** OpenAPI 3.1 document of the API. The schemas come from the DTOs, so they cannot be out of date. */
val openApi: JsonObject by lazy {
    val schemas = sortedMapOf<String, JsonElement>()
    val paths =
        endpoints.groupBy { "/api${it.path}" }.mapValues { (_, methods) ->
            JsonObject(methods.associate { it.method.value.lowercase() to it.toJson(schemas) })
        }
    reference(schema<ErrorDto>(), schemas)
    buildJsonObject {
        put("openapi", "3.1.0")
        putJsonObject("info") {
            put("title", "Budget Buddy")
            put("version", "1.0.0")
            put("description", "Amounts ending in Minor are cents. Every error has a stable code.")
        }
        put("paths", JsonObject(paths))
        putJsonObject("components") {
            put("schemas", JsonObject(schemas))
            putJsonObject("securitySchemes") {
                putJsonObject("session") {
                    put("type", "http")
                    put("scheme", "bearer")
                }
            }
        }
    }
}

private fun Endpoint.toJson(schemas: MutableMap<String, JsonElement>): JsonObject =
    buildJsonObject {
        put("summary", summary)
        putJsonArray("tags") { add(JsonPrimitive(path.split('/')[1].substringBefore('.'))) }
        if (!isPublic) {
            putJsonArray("security") { add(buildJsonObject { putJsonArray("session") {} }) }
        }
        val parameters =
            query.map { parameter(it, "query") } +
                Regex("""\{(\w+)}""").findAll(path).map { parameter(it.groupValues[1], "path") }
        if (parameters.isNotEmpty()) put("parameters", JsonArray(parameters))
        request?.let {
            putJsonObject("requestBody") {
                put("required", true)
                put("content", content("application/json", it, schemas))
            }
        }
        putJsonObject("responses") {
            putJsonObject(status) {
                put("description", if (response == null) "Done" else "OK")
                response?.let { put("content", content(contentType, it, schemas)) }
            }
            putJsonObject("default") {
                put("description", "Error with its code")
                put("content", content("application/json", schema<ErrorDto>(), schemas))
            }
        }
    }

private fun parameter(
    name: String,
    place: String,
): JsonObject =
    buildJsonObject {
        put("name", name)
        put("in", place)
        put("required", place == "path")
        putJsonObject("schema") { put("type", if (name == "limit" || name == "offset") "integer" else "string") }
    }

private fun content(
    type: String,
    descriptor: SerialDescriptor,
    schemas: MutableMap<String, JsonElement>,
): JsonObject = buildJsonObject { putJsonObject(type) { put("schema", reference(descriptor, schemas)) } }

/** The schema of [descriptor]; that of a DTO is added to [schemas] and only referred to here. */
@OptIn(ExperimentalSerializationApi::class)
private fun reference(
    descriptor: SerialDescriptor,
    schemas: MutableMap<String, JsonElement>,
): JsonObject {
    val name = descriptor.serialName.removeSuffix("?").substringAfterLast('.')
    val schema =
        when (descriptor.kind) {
            PrimitiveKind.STRING -> {
                type("string")
            }

            PrimitiveKind.BOOLEAN -> {
                type("boolean")
            }

            PrimitiveKind.INT, PrimitiveKind.LONG -> {
                type("integer")
            }

            StructureKind.LIST -> {
                JsonObject(type("array") + ("items" to reference(descriptor.getElementDescriptor(0), schemas)))
            }

            StructureKind.CLASS -> {
                if (name !in schemas) {
                    schemas[name] = JsonObject(emptyMap())
                    schemas[name] = objectSchema(descriptor, schemas)
                }
                JsonObject(mapOf("\$ref" to JsonPrimitive("#/components/schemas/$name")))
            }

            else -> {
                type("object")
            }
        }
    if (!descriptor.isNullable) return schema
    return JsonObject(mapOf("anyOf" to JsonArray(listOf(schema, type("null")))))
}

@OptIn(ExperimentalSerializationApi::class)
private fun objectSchema(
    descriptor: SerialDescriptor,
    schemas: MutableMap<String, JsonElement>,
): JsonObject {
    val indices = 0 until descriptor.elementsCount
    return buildJsonObject {
        put("type", "object")
        put(
            "properties",
            JsonObject(
                indices.associate {
                    descriptor.getElementName(it) to
                        reference(descriptor.getElementDescriptor(it), schemas)
                },
            ),
        )
        putJsonArray("required") {
            indices
                .filterNot(
                    descriptor::isElementOptional,
                ).forEach { add(JsonPrimitive(descriptor.getElementName(it))) }
        }
    }
}

private fun type(name: String) = JsonObject(mapOf("type" to JsonPrimitive(name)))
