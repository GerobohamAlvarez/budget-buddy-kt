package com.budgetbuddy.reporting

import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.port.DayTotals
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.Openings
import com.budgetbuddy.reporting.application.port.PendingTotals
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.sharedkernel.domain.UserId

/** [ReportView] in memory, to test the context without a database. */
class InMemoryReportView : ReportView {
    private val transactions = mutableListOf<Triple<UserId, TransactionDetails, Int>>()
    private val opened = mutableListOf<AccountOpened>()

    override suspend fun add(
        userId: UserId,
        details: TransactionDetails,
        sign: Int,
    ) {
        transactions += Triple(userId, details, sign)
    }

    override suspend fun clearTotals() = transactions.clear()

    override suspend fun addOpening(event: AccountOpened) {
        opened += event
    }

    override suspend fun changeOpening(event: OpeningBalanceChanged) {
        opened.replaceAll {
            if (it.accountId ==
                event.accountId
            ) {
                it.copy(openingBalance = event.openingBalance)
            } else {
                it
            }
        }
    }

    override suspend fun clearOpenings() = opened.clear()

    private fun of(
        userId: UserId,
        status: TransactionStatus,
    ) = transactions.filter { it.first == userId && it.second.status == status }.map { it.second to it.third }

    private fun List<Pair<TransactionDetails, Int>>.total(kind: TransactionKind) =
        filter { it.first.kind == kind }.sumOf { (details, sign) -> details.amount.amountMinor * sign }

    override suspend fun months(userId: UserId): List<MonthTotals> =
        of(userId, TransactionStatus.PAID)
            .groupBy { YearMonth.from(it.first.date) }
            .toSortedMap()
            .map { (month, all) ->
                MonthTotals(month, all.total(TransactionKind.INCOME), all.total(TransactionKind.EXPENSE))
            }

    override suspend fun days(userId: UserId): List<DayTotals> =
        of(userId, TransactionStatus.PAID)
            .groupBy { it.first.date }
            .toSortedMap()
            .map { (day, all) ->
                DayTotals(day, all.total(TransactionKind.INCOME), all.total(TransactionKind.EXPENSE))
            }

    override suspend fun spending(
        userId: UserId,
        from: LocalDate,
        to: LocalDate,
    ): List<CategoryTotal> =
        of(userId, TransactionStatus.PAID)
            .filter { it.first.date in from..to }
            .groupBy { it.first.categoryId }
            .map { (category, all) -> CategoryTotal(category, all.total(TransactionKind.EXPENSE)) }
            .filter { it.amountMinor > 0 }
            .sortedByDescending { it.amountMinor }

    override suspend fun pending(
        userId: UserId,
        month: YearMonth,
    ): PendingTotals {
        val all = of(userId, TransactionStatus.PENDING).filter { YearMonth.from(it.first.date) == month }
        return PendingTotals(
            all.total(TransactionKind.INCOME),
            all.total(TransactionKind.EXPENSE),
            all.sumOf { it.second },
        )
    }

    override suspend fun openings(userId: UserId): Openings {
        val own = opened.filter { it.userId == userId }
        return Openings(own.sumOf { it.openingBalance.amountMinor }, own.minOfOrNull { it.openedOn })
    }
}
