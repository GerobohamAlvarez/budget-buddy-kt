package com.budgetbuddy.reporting.application.handler

import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

import com.budgetbuddy.reporting.application.port.DayTotals
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.reporting.application.query.CategoryChange
import com.budgetbuddy.reporting.application.query.GetPeriodReportQuery
import com.budgetbuddy.reporting.application.query.PeriodReport
import com.budgetbuddy.reporting.application.query.PeriodTotals
import com.budgetbuddy.reporting.application.query.WorthPoint
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** Handles [GetPeriodReportQuery]. */
class GetPeriodReportHandler(
    private val view: ReportView,
    private val clock: Clock,
) : QueryHandler<GetPeriodReportQuery, PeriodReport> {
    override val queryType = GetPeriodReportQuery::class

    override suspend fun handle(query: GetPeriodReportQuery): PeriodReport {
        val days = view.days(query.userId)
        val openings = view.openings(query.userId)
        val first = listOfNotNull(openings.firstDay, days.firstOrNull()?.day).minOrNull()
        val from = maxOf(query.from ?: LocalDate.MIN, minOf(first ?: query.to, query.to))
        val to = maxOf(minOf(query.to, LocalDate.now(clock)), from)
        val against = query.against?.takeIf { days.startBy(it.start) }
        val spent = view.spending(query.userId, from, to).associate { it.categoryId to it.amountMinor }
        val before =
            against
                ?.let { view.spending(query.userId, it.start, it.endInclusive) }
                .orEmpty()
                .associate { it.categoryId to it.amountMinor }
        return PeriodReport(
            from,
            to,
            days.totals(from, to),
            against?.let { days.totals(it.start, it.endInclusive) },
            (spent.keys + before.keys)
                .map { CategoryChange(it, spent[it] ?: 0, before[it] ?: 0) }
                .sortedByDescending { it.amountMinor },
            monthsOf(from, to).map { month ->
                val own = days.totals(maxOf(from, month.atDay(1)), minOf(to, month.atEndOfMonth()))
                MonthTotals(month, own.incomeMinor, own.expenseMinor)
            },
            drawnDays(from, to).map { day ->
                val invested = query.invested.lastOrNull { it.day <= day }
                // As in the evolution: what the funds cost left the accounts, and what they gained came back.
                val moved = invested?.run { valueMinor - costMinor + realizedMinor } ?: 0
                val saved = days.totals(LocalDate.MIN, day).run { incomeMinor - expenseMinor }
                WorthPoint(day, openings.totalMinor + saved + moved, invested)
            },
        )
    }

    /** A first month that is not whole is compared all the same. */
    private fun List<DayTotals>.startBy(day: LocalDate) =
        firstOrNull()?.let { YearMonth.from(it.day) <= YearMonth.from(day) } ?: false

    private fun List<DayTotals>.totals(
        from: LocalDate,
        to: LocalDate,
    ): PeriodTotals {
        val own = filter { it.day in from..to }
        return PeriodTotals(own.sumOf { it.incomeMinor }, own.sumOf { it.expenseMinor })
    }

    private fun monthsOf(
        from: LocalDate,
        to: LocalDate,
    ) = generateSequence(YearMonth.from(from)) { it.plusMonths(1) }.takeWhile { it <= YearMonth.from(to) }.toList()

    /** Every day of a short period, or the end of each month of a long one; and always where it starts and ends. */
    private fun drawnDays(
        from: LocalDate,
        to: LocalDate,
    ): List<LocalDate> {
        val start = from.minusDays(1)
        if (ChronoUnit.DAYS.between(from, to) <= DRAWN_BY_DAY) {
            return generateSequence(start) { it.plusDays(1) }.takeWhile { it <= to }.toList()
        }
        return listOf(start) + monthsOf(from, to).map { it.atEndOfMonth() }.filter { it < to } + to
    }

    private companion object {
        const val DRAWN_BY_DAY = 92L
    }
}
