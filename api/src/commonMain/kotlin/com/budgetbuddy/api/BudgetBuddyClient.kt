package com.budgetbuddy.api

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json

/** JSON of the API, the same on both sides. Unknown fields are ignored so each side can evolve. */
val ApiJson: Json = Json { ignoreUnknownKeys = true }

/** The API answered with an error; [code] is one of [ErrorCodes]. */
class ApiException(
    val status: Int,
    val code: String,
    message: String,
) : Exception(message)

/**
 * Client of the Budget Buddy API.
 *
 * @param http client with the engine of the platform.
 * @param baseUrl where the API is, without a trailing slash; empty for the same origin.
 * @param token the session token to send, read on every request.
 */
class BudgetBuddyClient(
    http: HttpClient,
    private val baseUrl: String = "",
    private val token: () -> String? = { null },
) {
    private val http =
        http.config {
            expectSuccess = false
            install(ContentNegotiation) { json(ApiJson) }
            defaultRequest { token()?.let { header(HttpHeaders.Authorization, "Bearer $it") } }
        }

    suspend fun health(): HealthDto = http.get("$baseUrl/api/health").orThrow().body()

    private suspend fun HttpResponse.orThrow(): HttpResponse {
        if (status.isSuccess()) return this
        val text = bodyAsText()
        val error =
            try {
                ApiJson.decodeFromString<ErrorDto>(text)
            } catch (_: SerializationException) {
                ErrorDto(ErrorCodes.INTERNAL, "Unexpected response with status ${status.value}")
            }
        throw ApiException(status.value, error.code, error.message)
    }
}
