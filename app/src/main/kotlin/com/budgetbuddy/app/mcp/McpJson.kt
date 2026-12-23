package com.budgetbuddy.app.mcp

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put

import com.budgetbuddy.api.ApiJson

/** The same shape the HTTP API returns. */
internal inline fun <reified T> list(
    name: String,
    values: List<T>,
): JsonObject = JsonObject(mapOf(name to JsonArray(values.map { ApiJson.encodeToJsonElement(it) })))

internal inline fun <reified T> asObject(value: T): JsonObject = ApiJson.encodeToJsonElement(value) as JsonObject

internal fun done(id: String): JsonObject =
    buildJsonObject {
        put("ok", true)
        put("id", id)
    }
