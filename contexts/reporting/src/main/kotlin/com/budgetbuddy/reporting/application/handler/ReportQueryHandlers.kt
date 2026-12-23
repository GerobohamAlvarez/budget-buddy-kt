package com.budgetbuddy.reporting.application.handler

import java.time.Clock
import java.time.YearMonth

import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.reporting.application.query.Forecast
import com.budgetbuddy.reporting.application.query.GetEvolutionQuery
import com.budgetbuddy.reporting.application.query.GetMonthlySummaryQuery
import com.budgetbuddy.reporting.application.query.GetSpendingByCategoryQuery
import com.budgetbuddy.reporting.application.query.GetYearEndForecastQuery
import com.budgetbuddy.reporting.application.query.MonthBalance
import com.budgetbuddy.reporting.application.query.MonthPoint
import com.budgetbuddy.reporting.application.query.MonthlySummary
import com.budgetbuddy.reporting.domain.YearEndForecast
import com.budgetbuddy.sharedkernel.application.QueryHandler

class GetMonthlySummaryHandler(
    private val view: ReportView,
) : QueryHandler<GetMonthlySummaryQuery, MonthlySummary> {
    override val queryType = GetMonthlySummaryQuery::class

    override suspend fun handle(query: GetMonthlySummaryQuery): MonthlySummary {
        val months = view.months(query.userId).associateBy { it.month }
        return MonthlySummary(
            months.at(query.month),
            months.at(query.month.minusMonths(1)),
            view.pending(query.userId, query.month),
        )
    }
}

class GetSpendingByCategoryHandler(
    private val view: ReportView,
) : QueryHandler<GetSpendingByCategoryQuery, List<CategoryTotal>> {
    override val queryType = GetSpendingByCategoryQuery::class

    override suspend fun handle(query: GetSpendingByCategoryQuery) = view.spending(query.userId, query.month)
}

class GetEvolutionHandler(
    private val view: ReportView,
) : QueryHandler<GetEvolutionQuery, List<MonthPoint>> {
    override val queryType = GetEvolutionQuery::class

    override suspend fun handle(query: GetEvolutionQuery): List<MonthPoint> {
        val stored = view.months(query.userId)
        val byMonth = stored.associateBy { it.month }
        val opening = view.openings(query.userId).totalMinor
        var saved = 0L
        return lastMonths(query.until).map { month ->
            val totals = byMonth.at(month)
            saved += totals.netMinor
            MonthPoint(totals, saved, opening + stored.netUntil(month))
        }
    }
}

/** The opening balance of an account counts in every month, so opening one does not look like saving. */
class GetYearEndForecastHandler(
    private val view: ReportView,
    private val clock: Clock,
) : QueryHandler<GetYearEndForecastQuery, Forecast?> {
    override val queryType = GetYearEndForecastQuery::class

    override suspend fun handle(query: GetYearEndForecastQuery): Forecast? {
        val current = YearMonth.now(clock)
        val stored = view.months(query.userId)
        val openings = view.openings(query.userId)
        val first = listOfNotNull(openings.firstMonth, stored.firstOrNull()?.month).minOrNull() ?: return null
        val history =
            lastMonths(current.minusMonths(1))
                .filter { it >= first }
                .map { MonthBalance(it, openings.totalMinor + stored.netUntil(it)) }
        if (history.size < YearEndForecast.MIN_MONTHS) return null
        val today = openings.totalMinor + stored.netUntil(current)
        val saving = YearEndForecast.monthlySaving(history.map { it.balanceMinor })
        return Forecast(
            history,
            today,
            saving,
            YearEndForecast.target(current),
            today + saving * YearEndForecast.monthsLeft(current),
        )
    }
}

private const val MONTHS = 12L

private fun lastMonths(until: YearMonth): List<YearMonth> = (MONTHS - 1 downTo 0).map { until.minusMonths(it) }

private fun Map<YearMonth, MonthTotals>.at(month: YearMonth) = this[month] ?: MonthTotals(month, 0, 0)

private val MonthTotals.netMinor get() = incomeMinor - expenseMinor

private fun List<MonthTotals>.netUntil(month: YearMonth) = filter { it.month <= month }.sumOf { it.netMinor }
