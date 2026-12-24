package com.budgetbuddy.reporting.application.handler

import java.time.Clock
import java.time.YearMonth
import java.time.temporal.ChronoUnit

import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.reporting.application.query.GetMoneyHabitsQuery
import com.budgetbuddy.reporting.application.query.MoneyHabits
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** Handles [GetMoneyHabitsQuery]. */
class GetMoneyHabitsHandler(
    private val view: ReportView,
    private val clock: Clock,
) : QueryHandler<GetMoneyHabitsQuery, MoneyHabits?> {
    override val queryType = GetMoneyHabitsQuery::class

    override suspend fun handle(query: GetMoneyHabitsQuery): MoneyHabits? {
        val current = YearMonth.now(clock)
        val used = view.months(query.userId).filter { it.month <= current }
        val first = used.minOfOrNull { it.month } ?: return null
        val to = if (first < current) current.minusMonths(1) else current
        val from = maxOf(first, to.minusMonths(MAX_MONTHS - 1))
        val own = used.filter { it.month in from..to }
        val count = ChronoUnit.MONTHS.between(from, to) + 1
        val expense = own.sumOf { it.expenseMinor }
        return MoneyHabits(
            from,
            to,
            own.sumOf { it.incomeMinor } / count,
            expense / count,
            view
                .spending(query.userId, from.atDay(1), to.atEndOfMonth())
                .map { it.copy(amountMinor = it.amountMinor / count) },
            own.maxByOrNull { it.expenseMinor } ?: MonthTotals(to, 0, 0),
            if (expense > 0) lasts(query.availableMinor, expense, count) else null,
        )
    }

    private fun lasts(
        availableMinor: Long,
        expenseMinor: Long,
        months: Long,
    ): Int = (maxOf(availableMinor, 0).toDouble() * TENTHS * months / expenseMinor).toInt()

    private companion object {
        const val MAX_MONTHS = 12L
        const val TENTHS = 10
    }
}
