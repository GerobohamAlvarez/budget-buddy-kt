package com.budgetbuddy.reporting.application.query

import java.time.LocalDate

import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.sharedkernel.domain.UserId

/**
 * What happened from [from], or from the first day of the user if it is null, to [to], both included, against what
 * happened in [against]. [invested] has the funds day by day; without funds, it is empty.
 */
data class GetPeriodReportQuery(
    val userId: UserId,
    val from: LocalDate?,
    val to: LocalDate,
    val against: ClosedRange<LocalDate>? = null,
    val invested: List<InvestedDay> = emptyList(),
) : ReportingQuery<PeriodReport>

/** What the funds were at the end of a day, as [InvestedMonth]. */
data class InvestedDay(
    val day: LocalDate,
    val valueMinor: Long,
    val costMinor: Long,
    val realizedMinor: Long,
)

/**
 * [from] and [to] leave out the days before the first one of the user and those to come. [previous] is null if there
 * was nothing yet at the start of the other period. [months] has each month, only with its days of the period.
 */
data class PeriodReport(
    val from: LocalDate,
    val to: LocalDate,
    val current: PeriodTotals,
    val previous: PeriodTotals?,
    val spending: List<CategoryChange>,
    val months: List<MonthTotals>,
    val worth: List<WorthPoint>,
)

/** Paid income and expenses, always positive. */
data class PeriodTotals(
    val incomeMinor: Long,
    val expenseMinor: Long,
)

/** What was spent in a category, and what in the other period. */
data class CategoryChange(
    val categoryId: CategoryId,
    val amountMinor: Long,
    val previousMinor: Long,
)

/** The balance of the accounts and the value of the funds at the end of [day]. The first point is the day before. */
data class WorthPoint(
    val day: LocalDate,
    val netWorthMinor: Long,
    val invested: InvestedDay? = null,
)
