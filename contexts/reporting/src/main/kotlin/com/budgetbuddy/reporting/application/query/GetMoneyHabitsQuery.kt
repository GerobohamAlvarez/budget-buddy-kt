package com.budgetbuddy.reporting.application.query

import java.time.YearMonth

import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.sharedkernel.domain.UserId

/** What a usual month of the user is like. [availableMinor] is the money they can use now. */
data class GetMoneyHabitsQuery(
    val userId: UserId,
    val availableMinor: Long,
) : ReportingQuery<MoneyHabits?>

/**
 * Averages of the last closed months, up to 12, from [from] to [to]; of the current one if there is no other. Null
 * without any paid transaction. [cushionTenths] is how many tenths of a month [GetMoneyHabitsQuery.availableMinor]
 * would last; null if nothing is spent.
 */
data class MoneyHabits(
    val from: YearMonth,
    val to: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val spending: List<CategoryTotal>,
    val dearest: MonthTotals,
    val cushionTenths: Int?,
)
