package com.budgetbuddy.app.http

import java.time.YearMonth

import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get

import com.budgetbuddy.api.CategoryComparisonDto
import com.budgetbuddy.api.CategorySpendingDto
import com.budgetbuddy.api.EvolutionMonthDto
import com.budgetbuddy.api.ForecastDto
import com.budgetbuddy.api.ForecastResponse
import com.budgetbuddy.api.MonthAmountsDto
import com.budgetbuddy.api.MonthBalanceDto
import com.budgetbuddy.api.MonthComparisonDto
import com.budgetbuddy.api.MonthlySummaryDto
import com.budgetbuddy.api.PendingDto
import com.budgetbuddy.app.Backend
import com.budgetbuddy.investments.application.query.GetPortfolioHistoryQuery
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.query.ListCategoriesQuery
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.query.CompareMonthsQuery
import com.budgetbuddy.reporting.application.query.Forecast
import com.budgetbuddy.reporting.application.query.GetEvolutionQuery
import com.budgetbuddy.reporting.application.query.GetMonthlySummaryQuery
import com.budgetbuddy.reporting.application.query.GetSpendingByCategoryQuery
import com.budgetbuddy.reporting.application.query.GetYearEndForecastQuery
import com.budgetbuddy.reporting.application.query.InvestedMonth
import com.budgetbuddy.reporting.application.query.MonthComparison
import com.budgetbuddy.sharedkernel.domain.UserId

fun Route.reportRoutes(backend: Backend) {
    get("/reports/summary") {
        call.respond(backend.monthlySummary(call.userId, call.monthOrCurrent(backend)))
    }
    get("/reports/evolution") {
        val points = backend.evolution(call.userId, call.monthOrCurrent(backend))
        call.respond(
            points.map {
                EvolutionMonthDto(
                    it.totals.month.toString(),
                    it.totals.incomeMinor,
                    it.totals.expenseMinor,
                    it.savedMinor,
                    it.netWorthMinor,
                    it.invested?.valueMinor,
                    it.invested?.costMinor,
                )
            },
        )
    }
    get("/reports/comparison") {
        val month = call.monthOrCurrent(backend)
        val comparison = backend.queryBus.ask(CompareMonthsQuery(call.userId, month))
        call.respond(comparison?.toDto(backend.queryBus.ask(ListCategoriesQuery(call.userId))) ?: MonthComparisonDto())
    }
    get("/reports/forecast") {
        call.respond(backend.forecast(call.userId))
    }
}

private suspend fun Backend.evolution(
    userId: UserId,
    until: YearMonth,
) = queryBus.ask(GetEvolutionQuery(userId, until, investedMonths(userId, until)))

internal suspend fun Backend.forecast(userId: UserId) =
    ForecastResponse(
        queryBus.ask(GetYearEndForecastQuery(userId, investedMonths(userId, YearMonth.now(clock))))?.toDto(),
    )

/** The year that ends in [until], from the first order on; empty without orders. */
private suspend fun Backend.investedMonths(
    userId: UserId,
    until: YearMonth,
): List<InvestedMonth> {
    // One month more than those that are asked for, so the forecast also has its 12 closed ones.
    val from = until.minusMonths(12)
    val months = queryBus.ask(GetPortfolioHistoryQuery(userId, from, until))
    return months
        .dropWhile { it.valueMinor == 0L && it.costMinor == 0L && it.realizedMinor == 0L }
        .map { InvestedMonth(it.month, it.valueMinor, it.costMinor, it.realizedMinor) }
}

internal suspend fun Backend.monthlySummary(
    userId: UserId,
    month: YearMonth,
): MonthlySummaryDto {
    val summary = queryBus.ask(GetMonthlySummaryQuery(userId, month))
    val categories = queryBus.ask(ListCategoriesQuery(userId)).associateBy { it.categoryId }
    val spending = queryBus.ask(GetSpendingByCategoryQuery(userId, month))
    return MonthlySummaryDto(
        summary.current.toDto(),
        summary.previous.toDto(),
        summary.pending.run { PendingDto(incomeMinor, expenseMinor, count) },
        spending.mapNotNull { spent ->
            categories[spent.categoryId]?.let { CategorySpendingDto(it.toDto(), spent.amountMinor) }
        },
    )
}

private fun MonthComparison.toDto(categories: List<CategoryView>): MonthComparisonDto {
    val byId = categories.associateBy { it.categoryId }
    return MonthComparisonDto(
        averagedMonths.map { it.toString() },
        this.categories.mapNotNull { compared ->
            byId[compared.categoryId]?.let {
                CategoryComparisonDto(it.toDto(), compared.amountMinor, compared.averageMinor, compared.earlierMinor)
            }
        },
    )
}

private fun MonthTotals.toDto() = MonthAmountsDto(month.toString(), incomeMinor, expenseMinor)

internal fun Forecast.toDto() =
    ForecastDto(
        history.map { MonthBalanceDto(it.month.toString(), it.balanceMinor) },
        todayMinor,
        monthlySavingMinor,
        target.toString(),
        targetMinor,
    )

/** The `month` of the query string, or the current one. */
internal fun ApplicationCall.monthOrCurrent(backend: Backend): YearMonth =
    query("month")?.let(::parseMonth) ?: YearMonth.now(backend.clock)
