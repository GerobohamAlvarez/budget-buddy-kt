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
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.NameRequest
import com.budgetbuddy.api.NewAccountRequest
import com.budgetbuddy.api.NewCategoryRequest
import com.budgetbuddy.api.TransactionDto
import com.budgetbuddy.api.TransactionPageDto
import com.budgetbuddy.api.TransactionRequest
import com.budgetbuddy.app.Backend
import com.budgetbuddy.ledger.application.command.ChangeCategoryColorCommand
import com.budgetbuddy.ledger.application.command.CreateCategoryCommand
import com.budgetbuddy.ledger.application.command.DeleteTransactionCommand
import com.budgetbuddy.ledger.application.command.OpenAccountCommand
import com.budgetbuddy.ledger.application.command.RecordTransactionCommand
import com.budgetbuddy.ledger.application.command.RenameAccountCommand
import com.budgetbuddy.ledger.application.command.RenameCategoryCommand
import com.budgetbuddy.ledger.application.command.TransactionData
import com.budgetbuddy.ledger.application.command.UpdateTransactionCommand
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.TransactionFilter
import com.budgetbuddy.ledger.application.port.TransactionView
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListTransactionsQuery
import com.budgetbuddy.ledger.domain.aggregate.AccountError
import com.budgetbuddy.ledger.domain.aggregate.CategoryError
import com.budgetbuddy.ledger.domain.aggregate.TransactionError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.getOrElse

fun Route.accountRoutes(backend: Backend) {
    get("/accounts") {
        call.respond(
            backend.queryBus.ask(ListAccountsQuery(call.userId)).map {
                AccountDto(it.accountId.value, it.name, it.type.apiName, it.balanceMinor)
            },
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

fun Route.categoryRoutes(backend: Backend) {
    get("/categories") {
        val kind = call.query("kind")?.let { parseEnum<TransactionKind>("kind", it) }
        call.respond(backend.queryBus.ask(ListCategoriesQuery(call.userId, kind)).map { it.toDto() })
    }
    post("/categories") {
        val request = call.receive<NewCategoryRequest>()
        val id = CategoryId()
        backend.commandBus
            .dispatch(
                CreateCategoryCommand(id, call.userId, request.name, parseEnum("kind", request.kind), request.color),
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

fun Route.transactionRoutes(backend: Backend) {
    get("/transactions") {
        val filter =
            TransactionFilter(
                month = call.query("month")?.let(::parseMonth),
                accountId = call.query("account")?.let { AccountId(it) },
                categoryId = call.query("category")?.let { CategoryId(it) },
                kind = call.query("kind")?.let { parseEnum<TransactionKind>("kind", it) },
                text = call.query("text"),
            )
        val page =
            backend.queryBus.ask(
                ListTransactionsQuery(
                    call.userId,
                    filter,
                    call.queryInt("limit") ?: DEFAULT_PAGE_SIZE,
                    call.queryInt("offset") ?: 0,
                ),
            )
        call.respond(TransactionPageDto(page.items.map { it.toDto() }, page.total, page.incomeMinor, page.expenseMinor))
    }
    post("/transactions") {
        val data = call.transactionData(backend)
        val id = TransactionId()
        backend.commandBus
            .dispatch(RecordTransactionCommand(id, call.userId, data))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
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

private const val DEFAULT_PAGE_SIZE = 50

/** The `{id}` of the path. */
internal val ApplicationCall.id: String get() = parameters.getOrFail("id")

private suspend fun ApplicationCall.transactionData(backend: Backend): TransactionData {
    val request = receive<TransactionRequest>()
    if (request.accountId.isBlank()) throw TransactionError.AccountNotFound.toApiError()
    if (request.categoryId.isBlank()) throw TransactionError.CategoryNotFound.toApiError()
    return TransactionData(
        AccountId(request.accountId),
        CategoryId(request.categoryId),
        Money(request.amountMinor, baseCurrency(backend)),
        parseDate(request.date),
        request.description,
    )
}

internal fun CategoryView.toDto() = CategoryDto(categoryId.value, name, kind.apiName, color)

internal fun TransactionView.toDto() =
    TransactionDto(
        transactionId.value,
        account.accountId.value,
        account.name,
        category.toDto(),
        amountMinor,
        date.toString(),
        description,
    )

internal fun AccountError.toApiError(): ApiError =
    when (this) {
        AccountError.NotFound -> notFound("Account")
        AccountError.AlreadyExists -> conflict("The account already exists")
        AccountError.InvalidName -> unprocessable(ErrorCodes.INVALID_NAME, NAME_RULE)
        AccountError.InvalidOpeningBalance -> unprocessable(ErrorCodes.INVALID_AMOUNT, "The balance is too large")
    }

internal fun CategoryError.toApiError(): ApiError =
    when (this) {
        CategoryError.NotFound -> notFound("Category")
        CategoryError.AlreadyExists -> conflict("The category already exists")
        CategoryError.InvalidName -> unprocessable(ErrorCodes.INVALID_NAME, NAME_RULE)
        CategoryError.InvalidColor -> unprocessable(ErrorCodes.INVALID_COLOR, "Colours are #RRGGBB")
        CategoryError.DuplicatedName -> conflict("There is a category with that name", ErrorCodes.CATEGORY_NAME_TAKEN)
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

        TransactionError.CategoryNotFound -> {
            unprocessable(ErrorCodes.CATEGORY_NOT_FOUND, "Category not found")
        }

        TransactionError.InvalidAmount -> {
            unprocessable(ErrorCodes.INVALID_AMOUNT, "The amount must be positive")
        }

        TransactionError.InvalidDescription -> {
            unprocessable(ErrorCodes.INVALID_DESCRIPTION, "The description allows up to 200 characters")
        }
    }

private const val NAME_RULE = "The name needs 1 to 80 characters"
