package com.budgetbuddy.app.http

import java.time.YearMonth

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

import com.budgetbuddy.api.BudgetDto
import com.budgetbuddy.api.BudgetRequest
import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.RecurrenceDto
import com.budgetbuddy.api.RecurrenceRequest
import com.budgetbuddy.api.TransferRequest
import com.budgetbuddy.app.Backend
import com.budgetbuddy.budgeting.application.command.RemoveBudgetCommand
import com.budgetbuddy.budgeting.application.command.SetBudgetCommand
import com.budgetbuddy.budgeting.application.query.GetBudgetProgressQuery
import com.budgetbuddy.budgeting.domain.aggregate.BudgetError
import com.budgetbuddy.ledger.application.command.ConvertTransactionCommand
import com.budgetbuddy.ledger.application.command.ConvertTransferCommand
import com.budgetbuddy.ledger.application.command.CreateRecurrenceCommand
import com.budgetbuddy.ledger.application.command.DeleteTransferCommand
import com.budgetbuddy.ledger.application.command.GenerateDueOccurrencesCommand
import com.budgetbuddy.ledger.application.command.RecordTransferCommand
import com.budgetbuddy.ledger.application.command.RecurrenceData
import com.budgetbuddy.ledger.application.command.RestoreTransferCommand
import com.budgetbuddy.ledger.application.command.StopRecurrenceCommand
import com.budgetbuddy.ledger.application.command.UpdateRecurrenceCommand
import com.budgetbuddy.ledger.application.command.UpdateTransferCommand
import com.budgetbuddy.ledger.application.port.RecurrenceRecord
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListRecurrencesQuery
import com.budgetbuddy.ledger.domain.aggregate.RecurrenceError
import com.budgetbuddy.ledger.domain.aggregate.TransferError
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Frequency
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse

fun Route.transferRoutes(backend: Backend) {
    post("/transfers") {
        val details = call.transferDetails(backend)
        val id = TransferId()
        backend.commandBus
            .dispatch(RecordTransferCommand(id, call.userId, details))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    put("/transfers/{id}") {
        val details = call.transferDetails(backend)
        backend.commandBus
            .dispatch(UpdateTransferCommand(TransferId(call.id), call.userId, details))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/transfers/{id}") {
        backend.commandBus
            .dispatch(DeleteTransferCommand(TransferId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    post("/transfers/{id}/restore") {
        backend.commandBus
            .dispatch(RestoreTransferCommand(TransferId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

/** What the user recorded as one thing and was the other. */
fun Route.conversionRoutes(backend: Backend) {
    post("/transactions/{id}/transfer") {
        val details = call.transferDetails(backend)
        val id = TransferId()
        backend.commandBus
            .dispatch(ConvertTransactionCommand(TransactionId(call.id), call.userId, id, details))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    post("/transfers/{id}/transaction") {
        val data = call.transactionData(backend)
        val id = TransactionId()
        backend.commandBus
            .dispatch(ConvertTransferCommand(TransferId(call.id), call.userId, id, data))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
}

private suspend fun ApplicationCall.transferDetails(backend: Backend): TransferDetails {
    val request = receive<TransferRequest>()
    if (request.fromAccountId.isBlank() || request.toAccountId.isBlank()) {
        throw TransferError.AccountNotFound.toApiError()
    }
    return TransferDetails(
        AccountId(request.fromAccountId),
        AccountId(request.toAccountId),
        Money(request.amountMinor, baseCurrency(backend)),
        parseDate(request.date),
        request.description,
    )
}

fun Route.recurrenceRoutes(backend: Backend) {
    get("/recurrences") {
        call.respond(backend.queryBus.ask(ListRecurrencesQuery(call.userId)).map { it.toDto() })
    }
    post("/recurrences") {
        val data = call.recurrenceData(backend)
        val id = RecurrenceId()
        backend.commandBus
            .dispatch(CreateRecurrenceCommand(id, call.userId, data))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    // What the daily job does, only for the user of the session.
    post("/recurrences/generate") {
        backend.commandBus
            .dispatch(GenerateDueOccurrencesCommand(call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    put("/recurrences/{id}") {
        val data = call.recurrenceData(backend)
        backend.commandBus
            .dispatch(UpdateRecurrenceCommand(RecurrenceId(call.id), call.userId, data))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/recurrences/{id}") {
        backend.commandBus
            .dispatch(StopRecurrenceCommand(RecurrenceId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

private suspend fun ApplicationCall.recurrenceData(backend: Backend): RecurrenceData {
    val request = receive<RecurrenceRequest>()
    if (request.accountId.isBlank()) throw RecurrenceError.AccountNotFound.toApiError()
    if (request.categoryId.isBlank()) throw RecurrenceError.CategoryNotFound.toApiError()
    return RecurrenceData(
        AccountId(request.accountId),
        CategoryId(request.categoryId),
        Money(request.amountMinor, baseCurrency(backend)),
        request.description,
        parseEnum<Frequency>("frequency", request.frequency),
        parseDate(request.startsOn),
        request.endsOn?.let(::parseDate),
    )
}

internal fun RecurrenceRecord.toDto() =
    RecurrenceDto(
        recurrenceId.value,
        details.accountId.value,
        details.categoryId.value,
        details.kind.apiName,
        details.amount.amountMinor,
        details.description,
        details.frequency.apiName,
        details.startsOn.toString(),
        details.endsOn?.toString(),
        nextDate?.toString(),
    )

fun Route.budgetRoutes(backend: Backend) {
    get("/budgets") {
        call.respond(backend.budgets(call.userId, call.monthOrCurrent(backend)))
    }
    put("/budgets/{id}") {
        val request = call.receive<BudgetRequest>()
        val limit = Money(request.limitMinor, call.baseCurrency(backend))
        backend.commandBus
            .dispatch(SetBudgetCommand(call.userId, CategoryId(call.id), limit))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/budgets/{id}") {
        backend.commandBus
            .dispatch(RemoveBudgetCommand(call.userId, CategoryId(call.id)))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

internal suspend fun Backend.budgets(
    userId: UserId,
    month: YearMonth,
): List<BudgetDto> {
    val categories = queryBus.ask(ListCategoriesQuery(userId)).associateBy { it.categoryId }
    return queryBus.ask(GetBudgetProgressQuery(userId, month)).mapNotNull { budget ->
        categories[budget.categoryId]?.let {
            BudgetDto(it.toDto(), budget.limitMinor, budget.spentMinor, budget.percentage, budget.level.apiName)
        }
    }
}

internal fun TransferError.toApiError(): ApiError =
    when (this) {
        TransferError.NotFound -> notFound("Transfer")
        TransferError.AlreadyExists -> conflict("The transfer already exists")
        TransferError.AccountNotFound -> unprocessable(ErrorCodes.ACCOUNT_NOT_FOUND, "Account not found")
        TransferError.AccountArchived -> conflict(ARCHIVED, ErrorCodes.ACCOUNT_ARCHIVED)
        TransferError.SameAccount -> unprocessable(ErrorCodes.SAME_ACCOUNT, "Choose two different accounts")
        TransferError.InvalidAmount -> unprocessable(ErrorCodes.INVALID_AMOUNT, "The amount must be positive")
        TransferError.InvalidDescription -> unprocessable(ErrorCodes.INVALID_DESCRIPTION, LONG_DESCRIPTION)
    }

internal fun RecurrenceError.toApiError(): ApiError =
    when (this) {
        RecurrenceError.NotFound -> notFound("Recurrence")
        RecurrenceError.AlreadyExists -> conflict("The recurrence already exists")
        RecurrenceError.AccountNotFound -> unprocessable(ErrorCodes.ACCOUNT_NOT_FOUND, "Account not found")
        RecurrenceError.AccountArchived -> conflict(ARCHIVED, ErrorCodes.ACCOUNT_ARCHIVED)
        RecurrenceError.CategoryNotFound -> unprocessable(ErrorCodes.CATEGORY_NOT_FOUND, "Category not found")
        RecurrenceError.InvalidAmount -> unprocessable(ErrorCodes.INVALID_AMOUNT, "The amount must be positive")
        RecurrenceError.InvalidDescription -> unprocessable(ErrorCodes.INVALID_DESCRIPTION, LONG_DESCRIPTION)
        RecurrenceError.InvalidPeriod -> unprocessable(ErrorCodes.INVALID_PERIOD, "It ends before it starts")
        RecurrenceError.Stopped -> conflict("The recurrence was stopped", ErrorCodes.RECURRENCE_STOPPED)
    }

internal fun BudgetError.toApiError(): ApiError =
    when (this) {
        BudgetError.NotFound -> notFound("Budget")
        BudgetError.CategoryNotFound -> notFound("Category")
        BudgetError.NotAnExpense -> unprocessable(ErrorCodes.NOT_AN_EXPENSE, "Only expense categories have a budget")
        BudgetError.InvalidAmount -> unprocessable(ErrorCodes.INVALID_AMOUNT, "The limit must be positive")
    }

private const val LONG_DESCRIPTION = "The description is missing or has more than 200 characters"
