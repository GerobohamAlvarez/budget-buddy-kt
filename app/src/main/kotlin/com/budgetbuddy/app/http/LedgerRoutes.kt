package com.budgetbuddy.app.http

import java.time.LocalDate

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import io.ktor.server.util.getOrFail

import com.budgetbuddy.api.AccountDto
import com.budgetbuddy.api.CategoryDto
import com.budgetbuddy.api.ColorRequest
import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.DayTotalDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.IconRequest
import com.budgetbuddy.api.NameRequest
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.OpeningBalanceRequest
import com.budgetbuddy.api.ReassignRequest
import com.budgetbuddy.api.SplitDto
import com.budgetbuddy.api.SplitRequest
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.app.Backend
import com.budgetbuddy.ledger.application.command.ArchiveAccountCommand
import com.budgetbuddy.ledger.application.command.ChangeCategoryColorCommand
import com.budgetbuddy.ledger.application.command.ChangeCategoryIconCommand
import com.budgetbuddy.ledger.application.command.ChangeOpeningBalanceCommand
import com.budgetbuddy.ledger.application.command.CreateCategoryCommand
import com.budgetbuddy.ledger.application.command.DeleteCategoryCommand
import com.budgetbuddy.ledger.application.command.DeleteTransactionCommand
import com.budgetbuddy.ledger.application.command.MarkTransactionPaidCommand
import com.budgetbuddy.ledger.application.command.OpenAccountCommand
import com.budgetbuddy.ledger.application.command.ReassignTransactionsCommand
import com.budgetbuddy.ledger.application.command.RecordSplitCommand
import com.budgetbuddy.ledger.application.command.RecordTransactionCommand
import com.budgetbuddy.ledger.application.command.RenameAccountCommand
import com.budgetbuddy.ledger.application.command.RenameCategoryCommand
import com.budgetbuddy.ledger.application.command.ReopenTransactionCommand
import com.budgetbuddy.ledger.application.command.RestoreAccountCommand
import com.budgetbuddy.ledger.application.command.RestoreTransactionCommand
import com.budgetbuddy.ledger.application.command.SkipOccurrenceCommand
import com.budgetbuddy.ledger.application.command.SplitTransactionCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.command.UpdateTransactionCommand
import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.port.MovementPage
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.application.query.CountTransactionsQuery
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListMovementsQuery
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.getOrElse

fun Route.accountRoutes(backend: Backend) {
    get("/accounts") {
        call.respond(
            backend.queryBus.ask(ListAccountsQuery(call.userId)).map { it.toDto() },
        )
    }
    post("/accounts") {
        val request = call.receive<NewAccountRequest>()
        val id = AccountId()
        backend.commandBus
            .dispatch(
                OpenAccountCommand(
                    id,
                    call.userId,
                    request.name,
                    parseEnum("type", request.type),
                    Money(request.openingBalanceMinor, call.baseCurrency(backend)),
                    LocalDate.now(backend.clock),
                ),
            ).getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    put("/accounts/{id}/name") {
        val request = call.receive<NameRequest>()
        backend.commandBus
            .dispatch(RenameAccountCommand(AccountId(call.id), call.userId, request.name))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.accountArchiveRoutes(backend: Backend) {
    put("/accounts/{id}/opening-balance") {
        val opening = Money(call.receive<OpeningBalanceRequest>().openingBalanceMinor, call.baseCurrency(backend))
        backend.commandBus
            .dispatch(ChangeOpeningBalanceCommand(AccountId(call.id), call.userId, opening))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    post("/accounts/{id}/archive") {
        backend.commandBus
            .dispatch(ArchiveAccountCommand(AccountId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    post("/accounts/{id}/restore") {
        backend.commandBus
            .dispatch(RestoreAccountCommand(AccountId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.categoryRoutes(backend: Backend) {
    get("/categories") {
        val kind = call.query("kind")?.let { parseEnum<TransactionKind>("kind", it) }
        val counts = backend.queryBus.ask(CountTransactionsQuery(call.userId))
        call.respond(
            backend.queryBus.ask(ListCategoriesQuery(call.userId, kind)).map {
                it.toDto().copy(transactionCount = counts[it.categoryId] ?: 0)
            },
        )
    }
    post("/categories") {
        val request = call.receive<NewCategoryRequest>()
        val id = CategoryId()
        backend.commandBus
            .dispatch(
                CreateCategoryCommand(
                    id,
                    call.userId,
                    request.name,
                    parseEnum("kind", request.kind),
                    request.color,
                    parseEnum("icon", request.icon),
                ),
            ).getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    put("/categories/{id}/name") {
        val request = call.receive<NameRequest>()
        backend.commandBus
            .dispatch(RenameCategoryCommand(CategoryId(call.id), call.userId, request.name))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    put("/categories/{id}/color") {
        val request = call.receive<ColorRequest>()
        backend.commandBus
            .dispatch(ChangeCategoryColorCommand(CategoryId(call.id), call.userId, request.color))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.categoryDeletionRoutes(backend: Backend) {
    put("/categories/{id}/icon") {
        val icon = parseEnum<CategoryIcon>("icon", call.receive<IconRequest>().icon)
        backend.commandBus
            .dispatch(ChangeCategoryIconCommand(CategoryId(call.id), call.userId, icon))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/categories/{id}") {
        val replacement = call.query("replacement")?.let { CategoryId(it) }
        backend.commandBus
            .dispatch(DeleteCategoryCommand(CategoryId(call.id), call.userId, replacement))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.transactionRoutes(backend: Backend) {
    get("/transactions") {
        val page =
            backend.queryBus.ask(
                ListMovementsQuery(
                    call.userId,
                    call.movementFilter(),
                    call.queryInt("limit") ?: DEFAULT_PAGE_SIZE,
                    call.queryInt("offset") ?: 0,
                ),
            )
        call.respond(page.toDto())
    }
    post("/transactions") {
        val data = call.transactionData(backend)
        val id = TransactionId()
        backend.commandBus
            .dispatch(RecordTransactionCommand(id, call.userId, data))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    post("/transactions/category") {
        val request = call.receive<ReassignRequest>()
        if (request.transactionIds.size > MAX_REASSIGNED || request.transactionIds.any { it.isBlank() }) {
            throw invalidRequest("Up to $MAX_REASSIGNED transactions at a time")
        }
        if (request.categoryId.isBlank()) throw TransactionError.CategoryNotFound.toApiError()
        val ids = request.transactionIds.map { TransactionId(it) }.toSet()
        backend.commandBus
            .dispatch(ReassignTransactionsCommand(ids, call.userId, CategoryId(request.categoryId)))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    put("/transactions/{id}") {
        val data = call.transactionData(backend)
        backend.commandBus
            .dispatch(UpdateTransactionCommand(TransactionId(call.id), call.userId, data))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/transactions/{id}") {
        backend.commandBus
            .dispatch(DeleteTransactionCommand(TransactionId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

fun Route.splitRoutes(backend: Backend) {
    post("/transactions/split") {
        val parts = call.splitParts(backend).associateBy { TransactionId() }
        backend.commandBus
            .dispatch(RecordSplitCommand(call.userId, parts))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, SplitDto(parts.keys.map { it.value }))
    }
    post("/transactions/{id}/split") {
        val parts = call.splitParts(backend)
        val others = parts.drop(1).associateBy { TransactionId() }
        backend.commandBus
            .dispatch(SplitTransactionCommand(TransactionId(call.id), call.userId, parts.first(), others))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, SplitDto(listOf(call.id) + others.keys.map { it.value }))
    }
}

private suspend fun ApplicationCall.splitParts(backend: Backend): List<TransactionData> {
    val request = receive<SplitRequest>()
    if (request.parts.size !in 2..MAX_PARTS) throw TransactionError.InvalidSplit.toApiError()
    return request.parts.map { part ->
        TransactionRequest(
            request.accountId,
            part.categoryId,
            part.amountMinor,
            request.date,
            request.description,
        ).toData(baseCurrency(backend))
    }
}

fun Route.occurrenceRoutes(backend: Backend) {
    post("/transactions/{id}/pay") {
        backend.commandBus
            .dispatch(MarkTransactionPaidCommand(TransactionId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    post("/transactions/{id}/skip") {
        backend.commandBus
            .dispatch(SkipOccurrenceCommand(TransactionId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    // They undo what the user has just done.
    post("/transactions/{id}/restore") {
        backend.commandBus
            .dispatch(RestoreTransactionCommand(TransactionId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    post("/transactions/{id}/reopen") {
        backend.commandBus
            .dispatch(ReopenTransactionCommand(TransactionId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

/** The filters of the query string, the same for the list and for the export. */
internal fun ApplicationCall.movementFilter() =
    MovementFilter(
        month = query("month")?.let(::parseMonth),
        accountId = query("account")?.let { AccountId(it) },
        categoryId = query("category")?.let { CategoryId(it) },
        kind = query("kind")?.let { parseEnum<MovementKind>("kind", it) },
        text = query("text"),
        origin = query("origin")?.let { parseEnum<TransactionOrigin>("origin", it) },
        status = query("status")?.let { parseEnum<TransactionStatus>("status", it) },
        from = query("from")?.let(::parseDate),
        to = query("to")?.let(::parseDate),
    )

private const val DEFAULT_PAGE_SIZE = 50
private const val MAX_PARTS = 20
internal const val MAX_REASSIGNED = 200

/** The `{id}` of the path. */
internal val ApplicationCall.id: String get() = parameters.getOrFail("id")

internal suspend fun ApplicationCall.transactionData(backend: Backend): TransactionData =
    receive<TransactionRequest>().toData(baseCurrency(backend))

private fun TransactionRequest.toData(currency: Currency): TransactionData {
    if (accountId.isBlank()) throw TransactionError.AccountNotFound.toApiError()
    if (categoryId.isBlank()) throw TransactionError.CategoryNotFound.toApiError()
    return TransactionData(
        AccountId(accountId),
        CategoryId(categoryId),
        Money(amountMinor, currency),
        parseDate(date),
        description,
    )
}

internal fun AccountView.toDto() =
    AccountDto(accountId.value, name, type.apiName, balanceMinor, archived, openingBalanceMinor)

internal fun CategoryView.toDto() = CategoryDto(categoryId.value, name, kind.apiName, color, icon = icon.apiName)

internal fun MovementPage.toDto() =
    TransactionPageDto(
        items.map { it.toDto() },
        total,
        incomeMinor,
        expenseMinor,
        days.map { DayTotalDto(it.date.toString(), it.netMinor) },
    )

internal fun MovementView.toDto() =
    TransactionDto(
        id = id,
        accountId = account.accountId.value,
        accountName = account.name,
        category = category?.toDto(),
        amountMinor = amountMinor,
        date = date.toString(),
        description = description,
        kind = kind.apiName,
        toAccountId = transferTo?.accountId?.value,
        toAccountName = transferTo?.name,
        status = status.apiName,
        origin = origin.apiName,
        isPart = isPart,
    )

internal fun AccountError.toApiError(): ApiError =
    when (this) {
        AccountError.NotFound -> notFound("Account")
        AccountError.AlreadyExists -> conflict("The account already exists")
        AccountError.InvalidName -> unprocessable(ErrorCodes.INVALID_NAME, NAME_RULE)
        AccountError.BalanceNotZero -> conflict("The balance is not zero", ErrorCodes.ACCOUNT_BALANCE_NOT_ZERO)
        AccountError.Archived -> conflict(ARCHIVED, ErrorCodes.ACCOUNT_ARCHIVED)
        AccountError.InUse -> conflict("Something pending uses the account", ErrorCodes.ACCOUNT_IN_USE)
        AccountError.InvalidOpeningBalance -> unprocessable(ErrorCodes.INVALID_AMOUNT, "The balance is too large")
    }

internal fun CategoryError.toApiError(): ApiError =
    when (this) {
        CategoryError.NotFound -> {
            notFound("Category")
        }

        CategoryError.AlreadyExists -> {
            conflict("The category already exists")
        }

        CategoryError.InvalidName -> {
            unprocessable(ErrorCodes.INVALID_NAME, NAME_RULE)
        }

        CategoryError.InvalidColor -> {
            unprocessable(ErrorCodes.INVALID_COLOR, "Colours are #RRGGBB")
        }

        CategoryError.InUse -> {
            conflict(
                "The category has transactions, recurrences or rules",
                ErrorCodes.CATEGORY_IN_USE,
            )
        }

        CategoryError.InvalidReplacement -> {
            unprocessable(
                ErrorCodes.INVALID_REPLACEMENT,
                "Choose another category of the same kind",
            )
        }

        CategoryError.DuplicatedName -> {
            conflict("There is a category with that name", ErrorCodes.CATEGORY_NAME_TAKEN)
        }
    }

internal fun TransactionError.toApiError(): ApiError =
    when (this) {
        TransactionError.NotFound -> {
            notFound("Transaction")
        }

        TransactionError.AlreadyExists -> {
            conflict("The transaction already exists")
        }

        TransactionError.AccountNotFound -> {
            unprocessable(ErrorCodes.ACCOUNT_NOT_FOUND, "Account not found")
        }

        TransactionError.AccountArchived -> {
            conflict(ARCHIVED, ErrorCodes.ACCOUNT_ARCHIVED)
        }

        TransactionError.NotPending -> {
            conflict(
                "Only pending transactions can be skipped, and only those that were can be pending again",
                ErrorCodes.NOT_PENDING,
            )
        }

        TransactionError.StillPending -> {
            conflict("Confirm the transaction before", ErrorCodes.STILL_PENDING)
        }

        TransactionError.CategoryNotFound -> {
            unprocessable(ErrorCodes.CATEGORY_NOT_FOUND, "Category not found")
        }

        TransactionError.AlreadyImported -> {
            conflict("Some rows were already imported", ErrorCodes.ALREADY_IMPORTED)
        }

        TransactionError.SameAccount -> {
            unprocessable(ErrorCodes.SAME_ACCOUNT, "Choose two different accounts")
        }

        TransactionError.InvalidSplit -> {
            unprocessable(ErrorCodes.INVALID_SPLIT, "A purchase is divided in 2 to $MAX_PARTS parts")
        }

        TransactionError.WrongKind -> {
            unprocessable(ErrorCodes.WRONG_KIND, "The category is not of the same kind as the transactions")
        }

        TransactionError.InvalidAmount -> {
            unprocessable(ErrorCodes.INVALID_AMOUNT, "The amount must be positive")
        }

        TransactionError.InvalidDescription -> {
            unprocessable(ErrorCodes.INVALID_DESCRIPTION, "The description allows up to 200 characters")
        }
    }

internal const val ARCHIVED = "The account is archived"
private const val NAME_RULE = "The name needs 1 to 80 characters"
