package com.budgetbuddy.reporting.application.query

import java.time.YearMonth

import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.PendingTotals
import com.budgetbuddy.sharedkernel.domain.UserId

data class GetMonthlySummaryQuery(
    val userId: UserId,
    val month: YearMonth,
) : ReportingQuery<MonthlySummary>

data class MonthlySummary(
    val current: MonthTotals,
    val previous: MonthTotals,
    val pending: PendingTotals,
)

/** Paid expenses of a month by category, the largest first. */
data class GetSpendingByCategoryQuery(
    val userId: UserId,
    val month: YearMonth,
) : ReportingQuery<List<CategoryTotal>>

/** What was spent in [month] in each category against what is usual. Null without two earlier months. */
data class CompareMonthsQuery(
    val userId: UserId,
    val month: YearMonth,
) : ReportingQuery<MonthComparison?>

/**
 * [averagedMonths] is how many earlier months the averages come from, up to 6. [categories] has first
 * those that go furthest over their average.
 */
data class MonthComparison(
    val averagedMonths: List<YearMonth>,
    val categories: List<CategoryComparison>,
)

/** [earlierMinor] has what was spent in each of the averaged months, the oldest first. */
data class CategoryComparison(
    val categoryId: CategoryId,
    val amountMinor: Long,
    val earlierMinor: List<Long>,
) {
    val averageMinor: Long get() = earlierMinor.sum() / earlierMinor.size
}

/** The 12 months that end in [until]. */
data class GetEvolutionQuery(
    val userId: UserId,
    val until: YearMonth,
) : ReportingQuery<List<MonthPoint>>

/** [savedMinor] adds up what was saved since the first month of the report. */
data class MonthPoint(
    val totals: MonthTotals,
    val savedMinor: Long,
    val netWorthMinor: Long,
)

/** Null with less than three closed months of history. */
data class GetYearEndForecastQuery(
    val userId: UserId,
) : ReportingQuery<Forecast?>

/** Balance of all the accounts at the end of a month. */
data class MonthBalance(
    val month: YearMonth,
    val balanceMinor: Long,
)

/** [history] has the closed months, up to 12. [target] is the last month of the forecast. */
data class Forecast(
    val history: List<MonthBalance>,
    val todayMinor: Long,
    val monthlySavingMinor: Long,
    val target: YearMonth,
    val targetMinor: Long,
)
