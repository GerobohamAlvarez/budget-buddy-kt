package com.budgetbuddy.app.http

import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

import com.budgetbuddy.api.AboutUserDto
import com.budgetbuddy.api.CategorySpendingDto
import com.budgetbuddy.api.FinancialOverviewDto
import com.budgetbuddy.api.FinancialOverviewResponse
import com.budgetbuddy.api.MonthAmountsDto
import com.budgetbuddy.api.SpendingReviewDto
import com.budgetbuddy.api.SpendingToReviewDto
import com.budgetbuddy.app.Backend
import com.budgetbuddy.app.mcp.approveProposal
import com.budgetbuddy.app.mcp.proposals
import com.budgetbuddy.identity.application.command.ChangeAboutUserCommand
import com.budgetbuddy.identity.application.query.GetAboutUserQuery
import com.budgetbuddy.identity.events.AboutUser
import com.budgetbuddy.identity.events.Housing
import com.budgetbuddy.identity.events.Work
import com.budgetbuddy.ledger.application.query.ListAccountsQuery
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.ledger.application.query.ListSpendingToReviewQuery
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.reporting.application.query.GetMoneyHabitsQuery
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.getOrElse

/** What helps the user, or their assistant, to think about their money. */
fun Route.adviceRoutes(backend: Backend) {
    get("/me/about") {
        val about = backend.queryBus.ask(GetAboutUserQuery(call.userId)) ?: throw notFound("User")
        call.respond(about.toDto())
    }
    put("/me/about") {
        backend.changeAbout(call.userId, call.receive<AboutUserDto>().toDomain())
        call.respond(HttpStatusCode.NoContent)
    }
    get("/me/proposals") {
        call.respond(backend.proposals(call.userId))
    }
    post("/me/proposals/{id}/approve") {
        backend.approveProposal(call.userId, call.id)
        call.respond(HttpStatusCode.NoContent)
    }
    delete("/me/proposals/{id}") {
        backend.mcpProposals.take(call.userId, call.id) ?: throw notFound("Proposal")
        call.respond(HttpStatusCode.NoContent)
    }
    get("/reports/overview") {
        call.respond(FinancialOverviewResponse(backend.financialOverview(call.userId)))
    }
    get("/reports/to-review") {
        call.respond(backend.spendingToReview(call.userId))
    }
}

internal suspend fun Backend.changeAbout(
    userId: UserId,
    about: AboutUser,
) = commandBus.dispatch(ChangeAboutUserCommand(userId, about)).getOrElse { throw it.toApiError() }

internal suspend fun Backend.financialOverview(userId: UserId): FinancialOverviewDto? {
    val available =
        queryBus
            .ask(ListAccountsQuery(userId))
            .filter { it.type != AccountType.INVESTMENT && !it.archived }
            .sumOf { it.balanceMinor }
    val habits = queryBus.ask(GetMoneyHabitsQuery(userId, available)) ?: return null
    val categories = queryBus.ask(ListCategoriesQuery(userId)).associateBy { it.categoryId }
    return FinancialOverviewDto(
        habits.from.toString(),
        habits.to.toString(),
        habits.incomeMinor,
        habits.expenseMinor,
        queryBus.ask(ListSpendingToReviewQuery(userId)).repeatedMonthlyMinor,
        available,
        funds(userId).sumOf { it.valueMinor ?: it.costMinor },
        habits.cushionTenths,
        habits.dearest.run { MonthAmountsDto(month.toString(), incomeMinor, expenseMinor) },
        habits.spending.mapNotNull { spent ->
            categories[spent.categoryId]?.let { CategorySpendingDto(it.toDto(), spent.amountMinor) }
        },
    )
}

internal suspend fun Backend.spendingToReview(userId: UserId): SpendingReviewDto {
    val review = queryBus.ask(ListSpendingToReviewQuery(userId))
    return SpendingReviewDto(
        review.items.map {
            SpendingToReviewDto(
                it.reason.apiName,
                it.description,
                it.category?.toDto(),
                it.amountMinor,
                it.previousMinor,
                it.times,
                it.lastOn.toString(),
                it.yearlyMinor,
            )
        },
        review.repeatedMonthlyMinor,
    )
}

internal fun AboutUser.toDto() =
    AboutUserDto(
        people,
        dependents,
        housing?.apiName,
        work?.apiName,
        debtMinor,
        debtMonthlyMinor,
        debtInterest,
        cushionMonths,
        note,
        shared,
    )

private fun AboutUserDto.toDomain() =
    AboutUser(
        people,
        dependents,
        housing?.let { parseEnum<Housing>("housing", it) },
        work?.let { parseEnum<Work>("work", it) },
        debtMinor,
        debtMonthlyMinor,
        debtInterest,
        cushionMonths,
        note,
        shared,
    )
