package com.budgetbuddy.api

import kotlinx.serialization.Serializable

/** Paid income and expenses of a month (`yyyy-MM`), always positive. */
@Serializable
data class MonthAmountsDto(
    val month: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

/** What waits for confirmation in the month: it does not count yet. */
@Serializable
data class PendingDto(
    val incomeMinor: Long,
    val expenseMinor: Long,
    val count: Int,
)

@Serializable
data class CategorySpendingDto(
    val category: CategoryDto,
    val amountMinor: Long,
)

/** [spending] has the paid expenses by category, the largest first. */
@Serializable
data class MonthlySummaryDto(
    val current: MonthAmountsDto,
    val previous: MonthAmountsDto,
    val pending: PendingDto,
    val spending: List<CategorySpendingDto>,
)

/**
 * [savedMinor] adds up from the first month of the report; [netWorthMinor] is the balance of every account and the
 * value of the funds, that is also in [fundsMinor]; what they cost is [fundsCostMinor]. Null without funds.
 */
@Serializable
data class EvolutionMonthDto(
    val month: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val savedMinor: Long,
    val netWorthMinor: Long,
    val fundsMinor: Long? = null,
    val fundsCostMinor: Long? = null,
)

@Serializable
data class MonthBalanceDto(
    val month: String,
    val balanceMinor: Long,
)

/** Straight line over the balances at the end of the last 12 months, up to December. */
@Serializable
data class ForecastDto(
    val history: List<MonthBalanceDto>,
    val todayMinor: Long,
    val monthlySavingMinor: Long,
    val targetMonth: String,
    val targetMinor: Long,
)

/** [forecast] is null with less than three closed months of history. */
@Serializable
data class ForecastResponse(
    val forecast: ForecastDto?,
)

/** What was spent in each category against its average in [averagedMonths] (`yyyy-MM`), the furthest over it first. */
@Serializable
data class MonthComparisonDto(
    val averagedMonths: List<String> = emptyList(),
    val categories: List<CategoryComparisonDto> = emptyList(),
)

/** [earlierMinor] has what was spent in each of the averaged months. */
@Serializable
data class CategoryComparisonDto(
    val category: CategoryDto,
    val amountMinor: Long,
    val averageMinor: Long,
    val earlierMinor: List<Long>,
)
