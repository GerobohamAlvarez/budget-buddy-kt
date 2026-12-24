package com.budgetbuddy.reporting.application.port

import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.sharedkernel.domain.UserId

/** Paid income and expenses of a month, always positive. */
data class MonthTotals(
    val month: YearMonth,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

/** The same of a day. */
data class DayTotals(
    val day: LocalDate,
    val incomeMinor: Long,
    val expenseMinor: Long,
)

data class CategoryTotal(
    val categoryId: CategoryId,
    val amountMinor: Long,
)

/** What waits for confirmation and does not count yet. */
data class PendingTotals(
    val incomeMinor: Long = 0,
    val expenseMinor: Long = 0,
    val count: Int = 0,
)

/** Opening balances of every account, and the day of the first one. */
data class Openings(
    val totalMinor: Long = 0,
    val firstDay: LocalDate? = null,
)

/** Read model of the reports: totals by day and category, and opening balances. */
interface ReportView {
    /** Adds, or takes away if [sign] is -1, a transaction. */
    suspend fun add(
        userId: UserId,
        details: TransactionDetails,
        sign: Int,
    )

    suspend fun clearTotals()

    suspend fun addOpening(event: AccountOpened)

    suspend fun changeOpening(event: OpeningBalanceChanged)

    suspend fun clearOpenings()

    /** By month; those without paid transactions are left out. */
    suspend fun months(userId: UserId): List<MonthTotals>

    /** By day; those without paid transactions are left out. */
    suspend fun days(userId: UserId): List<DayTotals>

    /** Paid expenses from [from] to [to], both included, the largest first. */
    suspend fun spending(
        userId: UserId,
        from: LocalDate,
        to: LocalDate,
    ): List<CategoryTotal>

    suspend fun pending(
        userId: UserId,
        month: YearMonth,
    ): PendingTotals

    suspend fun openings(userId: UserId): Openings
}
