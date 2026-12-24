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

/**
 * What the funds of a user were at the end of a month: their value, what the units they still had cost, and what
 * every sale until then gained. Funds belong to another context, so whoever asks for a report brings them.
 */
data class InvestedMonth(
    val month: YearMonth,
    val valueMinor: Long,
    val costMinor: Long,
    val realizedMinor: Long,
)

/** The 12 months that end in [until]. Without funds, [invested] is empty. */
data class GetEvolutionQuery(
    val userId: UserId,
    val until: YearMonth,
    val invested: List<InvestedMonth> = emptyList(),
) : ReportingQuery<List<MonthPoint>>

/**
 * [savedMinor] adds up what was saved since the first month of the report. [netWorthMinor] is the balance of the
 * accounts and the value of the funds, that [invested] has apart; null without funds.
 */
data class MonthPoint(
    val totals: MonthTotals,
    val savedMinor: Long,
    val netWorthMinor: Long,
    val invested: InvestedMonth? = null,
)

/** Null with less than three closed months of history. The funds count as what they cost, so investing is not spending. */
data class GetYearEndForecastQuery(
    val userId: UserId,
    val invested: List<InvestedMonth> = emptyList(),
) : ReportingQuery<Forecast?>

/** Balance of all the accounts, and what the funds cost, at the end of a month. */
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
