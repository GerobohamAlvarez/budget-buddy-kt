package com.budgetbuddy.api

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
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

    suspend fun health(): HealthDto = get("/health").body()

    /** Creates the user and signs in. */
    suspend fun register(request: RegisterRequest): SessionDto = send(HttpMethod.Post, "/auth/register", request).body()

    suspend fun login(request: LoginRequest): SessionDto = send(HttpMethod.Post, "/auth/login", request).body()

    suspend fun profile(): ProfileDto = get("/me").body()

    suspend fun updateProfile(request: UpdateProfileRequest) {
        send(HttpMethod.Put, "/me/profile", request)
    }

    suspend fun changePreferences(preferences: PreferencesDto) {
        send(HttpMethod.Put, "/me/preferences", preferences)
    }

    suspend fun accounts(): List<AccountDto> = get("/accounts").body()

    suspend fun openAccount(request: NewAccountRequest): String =
        send(HttpMethod.Post, "/accounts", request).body<CreatedDto>().id

    suspend fun renameAccount(
        id: String,
        name: String,
    ) {
        send(HttpMethod.Put, "/accounts/$id/name", NameRequest(name))
    }

    /** Categories of [kind], or all of them. */
    suspend fun categories(kind: String? = null): List<CategoryDto> = get("/categories", "kind" to kind).body()

    suspend fun createCategory(request: NewCategoryRequest): String =
        send(HttpMethod.Post, "/categories", request).body<CreatedDto>().id

    suspend fun renameCategory(
        id: String,
        name: String,
    ) {
        send(HttpMethod.Put, "/categories/$id/name", NameRequest(name))
    }

    suspend fun changeCategoryColor(
        id: String,
        color: String,
    ) {
        send(HttpMethod.Put, "/categories/$id/color", ColorRequest(color))
    }

    /** One page of transactions, newest first. */
    suspend fun transactions(
        filter: TransactionFilterDto = TransactionFilterDto(),
        limit: Int = 50,
        offset: Int = 0,
    ): TransactionPageDto =
        get(
            "/transactions",
            "month" to filter.month,
            "account" to filter.accountId,
            "category" to filter.categoryId,
            "kind" to filter.kind,
            "text" to filter.text,
            "limit" to limit,
            "offset" to offset,
        ).body()

    suspend fun recordTransaction(request: TransactionRequest): String =
        send(HttpMethod.Post, "/transactions", request).body<CreatedDto>().id

    suspend fun updateTransaction(
        id: String,
        request: TransactionRequest,
    ) {
        send(HttpMethod.Put, "/transactions/$id", request)
    }

    suspend fun deleteTransaction(id: String) {
        http.delete("$baseUrl/api/transactions/$id").orThrow()
    }

    /** Sends the [parameters] that are not null. */
    private suspend fun get(
        path: String,
        vararg parameters: Pair<String, Any?>,
    ): HttpResponse =
        http
            .get("$baseUrl/api$path") {
                parameters.forEach { (name, value) -> parameter(name, value) }
            }.orThrow()

    private suspend inline fun <reified T> send(
        method: HttpMethod,
        path: String,
        body: T,
    ): HttpResponse =
        http
            .request("$baseUrl/api$path") {
                this.method = method
                contentType(ContentType.Application.Json)
                setBody(body)
            }.orThrow()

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
