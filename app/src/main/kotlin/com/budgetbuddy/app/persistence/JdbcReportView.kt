package com.budgetbuddy.app.persistence

import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.reporting.application.port.CategoryTotal
import com.budgetbuddy.reporting.application.port.MonthTotals
import com.budgetbuddy.reporting.application.port.Openings
import com.budgetbuddy.reporting.application.port.PendingTotals
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcReportView(
    private val database: Database,
) : ReportView {
    override suspend fun add(
        userId: UserId,
        details: TransactionDetails,
        sign: Int,
    ) {
        database.execute(
            """
            INSERT INTO report_totals (user_id, month, category_id, kind, status, amount_minor, count)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (user_id, month, category_id, kind, status) DO UPDATE SET
                amount_minor = report_totals.amount_minor + excluded.amount_minor,
                count = report_totals.count + excluded.count
            """,
            userId.value,
            details.date.withDayOfMonth(1),
            details.categoryId.value,
            details.kind.name,
            details.status.name,
            sign * details.amount.amountMinor,
            sign,
        )
    }

    override suspend fun clearTotals() {
        database.execute("TRUNCATE report_totals")
    }

    override suspend fun addOpening(event: AccountOpened) {
        database.execute(
            "INSERT INTO report_openings (account_id, user_id, opened_on, opening_minor) VALUES (?, ?, ?, ?)",
            event.accountId.value,
            event.userId.value,
            event.openedOn,
            event.openingBalance.amountMinor,
        )
    }

    override suspend fun changeOpening(event: OpeningBalanceChanged) {
        database.execute(
            "UPDATE report_openings SET opening_minor = ? WHERE account_id = ?",
            event.openingBalance.amountMinor,
            event.accountId.value,
        )
    }

    override suspend fun clearOpenings() {
        database.execute("TRUNCATE report_openings")
    }

    override suspend fun months(userId: UserId): List<MonthTotals> =
        database.query(
            "SELECT month, $INCOME, $EXPENSE FROM report_totals WHERE user_id = ? AND status = 'PAID' " +
                "GROUP BY month HAVING sum(count) > 0 ORDER BY month",
            userId.value,
        ) { MonthTotals(YearMonth.from(it.getObject(1, LocalDate::class.java)), it.getLong(2), it.getLong(3)) }

    override suspend fun spending(
        userId: UserId,
        month: YearMonth,
    ): List<CategoryTotal> =
        database.query(
            """
            SELECT category_id, amount_minor FROM report_totals
            WHERE user_id = ? AND month = ? AND status = 'PAID' AND kind = 'EXPENSE' AND count > 0
            ORDER BY amount_minor DESC, category_id
            """,
            userId.value,
            month.atDay(1),
        ) { CategoryTotal(CategoryId(it.getString(1)), it.getLong(2)) }

    override suspend fun pending(
        userId: UserId,
        month: YearMonth,
    ): PendingTotals =
        database
            .query(
                "SELECT $INCOME, $EXPENSE, coalesce(sum(count), 0) FROM report_totals " +
                    "WHERE user_id = ? AND month = ? AND status = 'PENDING'",
                userId.value,
                month.atDay(1),
            ) { PendingTotals(it.getLong(1), it.getLong(2), it.getInt(3)) }
            .single()

    override suspend fun openings(userId: UserId): Openings =
        database
            .query(
                "SELECT coalesce(sum(opening_minor), 0), min(opened_on) FROM report_openings WHERE user_id = ?",
                userId.value,
            ) { Openings(it.getLong(1), it.getObject(2, LocalDate::class.java)?.let(YearMonth::from)) }
            .single()

    private companion object {
        const val INCOME = "coalesce(sum(amount_minor) FILTER (WHERE kind = 'INCOME'), 0)"
        const val EXPENSE = "coalesce(sum(amount_minor) FILTER (WHERE kind = 'EXPENSE'), 0)"
    }
}
