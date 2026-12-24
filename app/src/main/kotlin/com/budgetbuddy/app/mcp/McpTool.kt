package com.budgetbuddy.app.mcp

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.http.invalidRequest
import com.budgetbuddy.sharedkernel.domain.UserId

/** A tool for assistants. One file for each: it checks the arguments, uses the buses and returns JSON. */
class McpTool(
    val name: String,
    val description: String,
    /** Changes data, so it needs a `read_write` token. None of them deletes. */
    val writes: Boolean = false,
    /** One of the few of an `advice` token. It gives figures already worked out, and hardly any text of others. */
    val advises: Boolean = false,
    /** What it changes always waits for the user, even with a `read_write` token. */
    val alwaysProposes: Boolean = false,
    val parameters: List<McpParameter> = emptyList(),
    val run: suspend McpRequest.() -> JsonObject,
)

class McpParameter(
    val name: String,
    val description: String,
    val type: String = "string",
    val required: Boolean = false,
    val options: List<String> = emptyList(),
) {
    fun schema(): JsonObject =
        buildJsonObject {
            put("type", type)
            put("description", description)
            if (type == "array") put("items", buildJsonObject { put("type", "string") })
            if (options.isNotEmpty()) put("enum", JsonArray(options.map(::JsonPrimitive)))
        }
}

/** A call: the user comes from the token, never from the [arguments]. */
class McpRequest(
    val backend: Backend,
    val userId: UserId,
    private val arguments: Map<String, JsonElement>,
) {
    /** The argument, or null if it is missing or empty. */
    fun text(name: String): String? = (arguments[name] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    fun requiredText(name: String): String = text(name) ?: throw invalidRequest("$name is required")

    fun requiredNumber(name: String): Long = number(name) ?: throw invalidRequest("$name is required")

    /** Null only if it is missing: one that is not a number is an error. */
    fun number(name: String): Long? {
        val value = arguments[name]?.takeIf { it !is JsonNull } ?: return null
        return (value as? JsonPrimitive)?.longOrNull ?: throw invalidRequest("$name must be a whole number")
    }

    /** False if it is missing. */
    fun flag(name: String): Boolean {
        val value = arguments[name]?.takeIf { it !is JsonNull } ?: return false
        return (value as? JsonPrimitive)?.booleanOrNull ?: throw invalidRequest("$name must be true or false")
    }

    fun requiredTexts(name: String): List<String> {
        val values = (arguments[name] as? JsonArray)?.map { (it as? JsonPrimitive)?.contentOrNull }
        if (values.isNullOrEmpty() || values.any { it.isNullOrBlank() }) {
            throw invalidRequest("$name must be a list of texts, and not empty")
        }
        return values.filterNotNull()
    }
}

internal val MONTH = McpParameter("month", "Month as yyyy-MM. The current month if it is missing.")
internal const val CENTS = "Amounts ending in Minor are whole cents of the base currency of the user (1250 is 12.50)."
