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

import com.budgetbuddy.api.CreatedDto
import com.budgetbuddy.api.ErrorCodes
import com.budgetbuddy.api.SavingsGoalDto
import com.budgetbuddy.api.SavingsGoalRequest
import com.budgetbuddy.app.Backend
import com.budgetbuddy.budgeting.application.command.ChangeSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.CreateSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.DeleteSavingsGoalCommand
import com.budgetbuddy.budgeting.application.query.ListSavingsGoalsQuery
import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.domain.policy.SavingsPlan
import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse

fun Route.savingsGoalRoutes(backend: Backend) {
    get("/goals") {
        call.respond(backend.savingsGoals(call.userId))
    }
    post("/goals") {
        val id = SavingsGoalId()
        backend.commandBus
            .dispatch(CreateSavingsGoalCommand(id, call.userId, call.goalDetails(backend)))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.Created, CreatedDto(id.value))
    }
    put("/goals/{id}") {
        backend.commandBus
            .dispatch(ChangeSavingsGoalCommand(SavingsGoalId(call.id), call.userId, call.goalDetails(backend)))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/goals/{id}") {
        backend.commandBus
            .dispatch(DeleteSavingsGoalCommand(SavingsGoalId(call.id), call.userId))
            .getOrElse { throw it.toApiError() }
        call.respond(HttpStatusCode.NoContent)
    }
}

/** The balance of an account belongs to the ledger, so it is joined to its goal here. */
private suspend fun Backend.savingsGoals(userId: UserId): List<SavingsGoalDto> {
    val balances = queryBus.ask(ListAccountsQuery(userId)).associate { it.accountId to it.balanceMinor }
    return queryBus.ask(ListSavingsGoalsQuery(userId)).map { goal ->
        val details = goal.details
        val saved = details.accountId?.let(balances::get) ?: details.saved.amountMinor
        val plan = SavingsPlan(details.target.amountMinor, saved, details.dueOn, LocalDate.now(clock))
        SavingsGoalDto(
            goal.savingsGoalId.value,
            details.name,
            plan.targetMinor,
            details.dueOn.toString(),
            plan.savedMinor,
            plan.percentage,
            plan.monthlyMinor,
            plan.status.apiName,
            details.accountId?.value,
        )
    }
}

private suspend fun ApplicationCall.goalDetails(backend: Backend): SavingsGoalDetails {
    val request = receive<SavingsGoalRequest>()
    val currency = baseCurrency(backend)
    val accountId = request.accountId
    if (accountId != null && backend.queryBus.ask(ListAccountsQuery(userId)).none { it.accountId.value == accountId }) {
        throw unprocessable(ErrorCodes.ACCOUNT_NOT_FOUND, "Account not found")
    }
    return SavingsGoalDetails(
        request.name,
        Money(request.targetMinor, currency),
        parseDate(request.dueOn),
        Money(request.savedMinor, currency),
        accountId?.let(::AccountId),
    )
}

private fun SavingsGoalError.toApiError(): ApiError =
    when (this) {
        SavingsGoalError.NotFound -> notFound("Savings goal")
        SavingsGoalError.AlreadyExists -> conflict("The savings goal already exists")
        SavingsGoalError.InvalidName -> unprocessable(ErrorCodes.INVALID_NAME, "The name needs 1 to 50 characters")
        SavingsGoalError.InvalidAmount -> unprocessable(ErrorCodes.INVALID_AMOUNT, "The amount must be positive")
        SavingsGoalError.PastDate -> unprocessable(ErrorCodes.PAST_DATE, "The day has already passed")
    }
