package com.budgetbuddy.reporting.application.handler

import java.time.Clock
import java.time.YearMonth

import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.reporting.application.query.CategoryComparison
import com.budgetbuddy.reporting.application.query.CompareMonthsQuery
import com.budgetbuddy.reporting.application.query.Forecast
import com.budgetbuddy.reporting.application.query.GetEvolutionQuery
import com.budgetbuddy.reporting.application.query.GetMonthlySummaryQuery
import com.budgetbuddy.reporting.application.query.GetSpendingByCategoryQuery
import com.budgetbuddy.reporting.application.query.GetYearEndForecastQuery
import com.budgetbuddy.reporting.application.query.InvestedMonth
import com.budgetbuddy.reporting.application.query.MonthBalance
import com.budgetbuddy.reporting.application.query.MonthComparison
import com.budgetbuddy.reporting.application.query.MonthPoint
import com.budgetbuddy.reporting.application.query.MonthlySummary
import com.budgetbuddy.reporting.domain.YearEndForecast
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.UserId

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

    override suspend fun handle(query: GetSpendingByCategoryQuery) =
        view.spending(query.userId, query.month.atDay(1), query.month.atEndOfMonth())
}

/** A month without expenses in a category lowers its average; those before the first transaction do not count. */
class CompareMonthsHandler(
    private val view: ReportView,
) : QueryHandler<CompareMonthsQuery, MonthComparison?> {
    override val queryType = CompareMonthsQuery::class

    override suspend fun handle(query: CompareMonthsQuery): MonthComparison? {
        val first =
            view
                .months(query.userId)
                .firstOrNull()
                ?.month ?: return null
        val earlier = (AVERAGED_MONTHS downTo 1).map { query.month.minusMonths(it) }.filter { it >= first }
        if (earlier.size < 2) return null
        val current = spent(query.userId, query.month)
        val before = earlier.map { spent(query.userId, it) }
        val categories =
            (before + current).flatMap { it.keys }.distinct().map { category ->
                CategoryComparison(category, current[category] ?: 0, before.map { it[category] ?: 0 })
            }
        return MonthComparison(earlier, categories.sortedByDescending { it.amountMinor - it.averageMinor })
    }

    private suspend fun spent(
        userId: UserId,
        month: YearMonth,
    ) = view.spending(userId, month.atDay(1), month.atEndOfMonth()).associate { it.categoryId to it.amountMinor }

    private companion object {
        const val AVERAGED_MONTHS = 6L
    }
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
            val invested = query.invested.at(month)
            // The orders took what the funds cost out of the accounts, and the sales brought back what they gained.
            val moved = invested?.run { realizedMinor - costMinor } ?: 0
            val accounts = opening + stored.netUntil(month) + moved
            MonthPoint(totals, saved, accounts + (invested?.valueMinor ?: 0), invested)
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
        val first =
            listOfNotNull(openings.firstDay?.let(YearMonth::from), stored.firstOrNull()?.month).minOrNull()
                ?: return null

        // The balance of the accounts plus the cost of the funds: buying changes nothing, and a sale adds its gain.
        fun balance(month: YearMonth) =
            openings.totalMinor + stored.netUntil(month) + (query.invested.at(month)?.realizedMinor ?: 0)
        val history =
            lastMonths(current.minusMonths(1))
                .filter { it >= first }
                .map { MonthBalance(it, balance(it)) }
        if (history.size < YearEndForecast.MIN_MONTHS) return null
        val today = balance(current)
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

/** Those of [month] or, if it has not come yet, the last ones. */
private fun List<InvestedMonth>.at(month: YearMonth) = lastOrNull { it.month <= month }

private val MonthTotals.netMinor get() = incomeMinor - expenseMinor

private fun List<MonthTotals>.netUntil(month: YearMonth) = filter { it.month <= month }.sumOf { it.netMinor }
