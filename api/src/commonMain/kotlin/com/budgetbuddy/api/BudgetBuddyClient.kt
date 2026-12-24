package com.budgetbuddy.api

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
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

/** The request did not get an answer: there is no network, or the server is stopped. */
class ConnectionException(
    cause: Throwable,
) : Exception("The server cannot be reached", cause)

/** In a browser, Ktor reports a lost connection as an [Error], which nobody expects to have to catch. */
private val ConnectionErrors =
    createClientPlugin("ConnectionErrors") {
        on(Send) { request ->
            try {
                proceed(request)
            } catch (failure: Error) {
                throw ConnectionException(failure)
            }
        }
    }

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
            install(ConnectionErrors)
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

    /** Corrects what the account had before its first transaction. */
    suspend fun changeOpeningBalance(
        id: String,
        openingBalanceMinor: Long,
    ) {
        send(HttpMethod.Put, "/accounts/$id/opening-balance", OpeningBalanceRequest(openingBalanceMinor))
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

    suspend fun changeCategoryIcon(
        id: String,
        icon: String,
    ) {
        send(HttpMethod.Put, "/categories/$id/icon", IconRequest(icon))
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
            "status" to filter.status,
            "origin" to filter.origin,
            "from" to filter.from,
            "to" to filter.to,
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

    /** Records a purchase already divided; the ids are those of its parts. */
    suspend fun recordSplit(request: SplitRequest): List<String> =
        send(HttpMethod.Post, "/transactions/split", request).body<SplitDto>().ids

    /** Divides a transaction, which stays as the first part. */
    suspend fun splitTransaction(
        id: String,
        request: SplitRequest,
    ): List<String> = send(HttpMethod.Post, "/transactions/$id/split", request).body<SplitDto>().ids

    /** Moves the transactions to a category of their kind; all of them, or none if it fails. */
    suspend fun reassignTransactions(request: ReassignRequest) {
        send(HttpMethod.Post, "/transactions/category", request)
    }

    suspend fun deleteTransaction(id: String) {
        delete("/transactions/$id")
    }

    /** Every transaction that [filter] accepts, as CSV. */
    suspend fun exportTransactions(filter: TransactionFilterDto = TransactionFilterDto()): String =
        get(
            "/transactions/export",
            "month" to filter.month,
            "account" to filter.accountId,
            "category" to filter.categoryId,
            "kind" to filter.kind,
            "text" to filter.text,
            "status" to filter.status,
            "origin" to filter.origin,
            "from" to filter.from,
            "to" to filter.to,
        ).bodyAsText()

    /** Confirms a pending transaction: from now on it counts. */
    suspend fun payTransaction(id: String) {
        post("/transactions/$id/pay")
    }

    /** This time the pending transaction does not happen. */
    suspend fun skipTransaction(id: String) {
        post("/transactions/$id/skip")
    }

    /** Undoes [deleteTransaction] or [skipTransaction]. */
    suspend fun restoreTransaction(id: String) {
        post("/transactions/$id/restore")
    }

    /** Undoes [payTransaction]. */
    suspend fun reopenTransaction(id: String) {
        post("/transactions/$id/reopen")
    }

    suspend fun recordTransfer(request: TransferRequest): String =
        send(HttpMethod.Post, "/transfers", request).body<CreatedDto>().id

    suspend fun updateTransfer(
        id: String,
        request: TransferRequest,
    ) {
        send(HttpMethod.Put, "/transfers/$id", request)
    }

    suspend fun deleteTransfer(id: String) {
        delete("/transfers/$id")
    }

    /** Undoes [deleteTransfer]. */
    suspend fun restoreTransfer(id: String) {
        post("/transfers/$id/restore")
    }

    /** The transaction was a transfer, which takes its place with another id. */
    suspend fun convertToTransfer(
        transactionId: String,
        request: TransferRequest,
    ): String = send(HttpMethod.Post, "/transactions/$transactionId/transfer", request).body<CreatedDto>().id

    /** The transfer was an expense or an income, which takes its place with another id. */
    suspend fun convertToTransaction(
        transferId: String,
        request: TransactionRequest,
    ): String = send(HttpMethod.Post, "/transfers/$transferId/transaction", request).body<CreatedDto>().id

    suspend fun archiveAccount(id: String) {
        post("/accounts/$id/archive")
    }

    suspend fun restoreAccount(id: String) {
        post("/accounts/$id/restore")
    }

    /** What the category has moves to [replacementId], needed only if it has something. */
    suspend fun deleteCategory(
        id: String,
        replacementId: String? = null,
    ) {
        http.delete("$baseUrl/api/categories/$id") { parameter("replacement", replacementId) }.orThrow()
    }

    suspend fun recurrences(): List<RecurrenceDto> = get("/recurrences").body()

    suspend fun createRecurrence(request: RecurrenceRequest): String =
        send(HttpMethod.Post, "/recurrences", request).body<CreatedDto>().id

    suspend fun updateRecurrence(
        id: String,
        request: RecurrenceRequest,
    ) {
        send(HttpMethod.Put, "/recurrences/$id", request)
    }

    suspend fun stopRecurrence(id: String) {
        delete("/recurrences/$id")
    }

    /** Generates now what the daily job would. */
    suspend fun generateOccurrences() {
        post("/recurrences/generate")
    }

    suspend fun rules(): List<RuleDto> = get("/rules").body()

    suspend fun createRule(request: RuleRequest): String =
        send(HttpMethod.Post, "/rules", request).body<CreatedDto>().id

    /** What is already there only changes with [applyRule]. */
    suspend fun changeRuleCategory(
        id: String,
        categoryId: String,
    ) {
        send(HttpMethod.Put, "/rules/$id/category", RuleCategoryRequest(categoryId))
    }

    suspend fun deleteRule(id: String) {
        delete("/rules/$id")
    }

    /** How many of the transactions already there would change with [applyRule]. */
    suspend fun ruleMatches(id: String): Int = get("/rules/$id/matches").body<RuleMatchesDto>().count

    suspend fun applyRule(id: String) {
        post("/rules/$id/apply")
    }

    suspend fun previewStatement(request: StatementRequest): StatementPreviewDto =
        send(HttpMethod.Post, "/imports/preview", request).body()

    suspend fun importTransactions(request: ImportRequest) {
        send(HttpMethod.Post, "/imports", request)
    }

    /** Budgets of [month], this one if it is null. */
    suspend fun budgets(month: String? = null): List<BudgetDto> = get("/budgets", "month" to month).body()

    suspend fun setBudget(
        categoryId: String,
        limitMinor: Long,
    ) {
        send(HttpMethod.Put, "/budgets/$categoryId", BudgetRequest(limitMinor))
    }

    suspend fun removeBudget(categoryId: String) {
        delete("/budgets/$categoryId")
    }

    suspend fun savingsGoals(): List<SavingsGoalDto> = get("/goals").body()

    suspend fun createSavingsGoal(request: SavingsGoalRequest): String =
        send(HttpMethod.Post, "/goals", request).body<CreatedDto>().id

    suspend fun changeSavingsGoal(
        id: String,
        request: SavingsGoalRequest,
    ) {
        send(HttpMethod.Put, "/goals/$id", request)
    }

    suspend fun completeSavingsGoal(id: String) {
        post("/goals/$id/complete")
    }

    suspend fun reopenSavingsGoal(id: String) {
        post("/goals/$id/reopen")
    }

    suspend fun deleteSavingsGoal(id: String) {
        delete("/goals/$id")
    }

    suspend fun portfolio(): PortfolioDto = get("/funds").body()

    suspend fun createFund(request: FundRequest): String =
        send(HttpMethod.Post, "/funds", request).body<CreatedDto>().id

    suspend fun changeFund(
        id: String,
        request: FundRequest,
    ) {
        send(HttpMethod.Put, "/funds/$id", request)
    }

    suspend fun recordOrder(
        fundId: String,
        request: OrderRequest,
    ): String = send(HttpMethod.Post, "/funds/$fundId/orders", request).body<CreatedDto>().id

    suspend fun correctOrder(
        fundId: String,
        id: String,
        request: OrderRequest,
    ) {
        send(HttpMethod.Put, "/funds/$fundId/orders/$id", request)
    }

    suspend fun deleteOrder(
        fundId: String,
        id: String,
    ) {
        delete("/funds/$fundId/orders/$id")
    }

    /** The newest first. */
    suspend fun prices(fundId: String): List<PriceDto> = get("/funds/$fundId/prices").body()

    /** Adds the price of a day, or changes it. */
    suspend fun savePrice(
        fundId: String,
        price: PriceDto,
    ) {
        send(HttpMethod.Post, "/funds/$fundId/prices", price)
    }

    suspend fun deletePrice(
        fundId: String,
        date: String,
    ) {
        delete("/funds/$fundId/prices/$date")
    }

    suspend fun previewPrices(request: PricesFileRequest): PricesPreviewDto =
        send(HttpMethod.Post, "/prices/preview", request).body()

    suspend fun loadPrices(request: LoadPricesRequest) {
        send(HttpMethod.Post, "/prices", request)
    }

    suspend fun monthlySummary(month: String? = null): MonthlySummaryDto =
        get("/reports/summary", "month" to month).body()

    /** The 12 months that end in [month], this one if it is null. */
    suspend fun evolution(month: String? = null): List<EvolutionMonthDto> =
        get("/reports/evolution", "month" to month).body()

    /** Empty until there are two months before [month]. */
    suspend fun comparison(month: String? = null): MonthComparisonDto =
        get("/reports/comparison", "month" to month).body()

    /** From [from], or from the first day if it is null, to [to], against what happened in [against]. */
    suspend fun periodReport(
        from: String?,
        to: String,
        against: Pair<String, String>? = null,
    ): PeriodReportDto =
        get(
            "/reports/period",
            "from" to from,
            "to" to to,
            "againstFrom" to against?.first,
            "againstTo" to against?.second,
        ).body()

    suspend fun forecast(): ForecastDto? = get("/reports/forecast").body<ForecastResponse>().forecast

    /** Ends every other session; the new one replaces this. */
    suspend fun changePassword(request: PasswordRequest): SessionDto =
        send(HttpMethod.Put, "/me/password", request).body()

    /** A newer token for the same session. */
    suspend fun renewSession(): SessionDto = post("/me/session").body()

    suspend fun accessTokens(): List<AccessTokenDto> = get("/me/tokens").body()

    suspend fun issueAccessToken(request: NewTokenRequest): IssuedTokenDto =
        send(HttpMethod.Post, "/me/tokens", request).body()

    suspend fun revokeAccessToken(id: String) {
        delete("/me/tokens/$id")
    }

    suspend fun revokeAccessTokens() {
        delete("/me/tokens")
    }

    /** The last calls of assistants, newest first. */
    suspend fun mcpCalls(): List<McpCallDto> = get("/me/mcp-calls").body()

    suspend fun aboutUser(): AboutUserDto = get("/me/about").body()

    suspend fun changeAboutUser(about: AboutUserDto) {
        send(HttpMethod.Put, "/me/about", about)
    }

    suspend fun proposals(): List<ProposalDto> = get("/me/proposals").body()

    suspend fun approveProposal(id: String) {
        post("/me/proposals/$id/approve")
    }

    suspend fun discardProposal(id: String) {
        delete("/me/proposals/$id")
    }

    suspend fun financialOverview(): FinancialOverviewDto? =
        get("/reports/overview").body<FinancialOverviewResponse>().overview

    suspend fun spendingToReview(): SpendingReviewDto = get("/reports/to-review").body()

    private suspend fun post(path: String) = http.post("$baseUrl/api$path").orThrow()

    private suspend fun delete(path: String) = http.delete("$baseUrl/api$path").orThrow()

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
