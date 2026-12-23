package com.budgetbuddy.app.persistence

import java.sql.ResultSet
import java.time.LocalDate

import com.budgetbuddy.ledger.application.port.RecurrenceRecord
import com.budgetbuddy.ledger.application.port.RecurrenceView
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.Frequency
import com.budgetbuddy.ledger.events.RecurrenceDetails
import com.budgetbuddy.ledger.events.RecurrenceId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcRecurrenceView(
    private val database: Database,
) : RecurrenceView {
    override suspend fun save(recurrence: RecurrenceRecord) {
        val details = recurrence.details
        database.execute(
            """
            INSERT INTO recurrences (recurrence_id, user_id, account_id, category_id, kind, amount_minor, currency,
                description, frequency, starts_on, ends_on, generated_through, next_date)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (recurrence_id) DO UPDATE SET
                account_id = excluded.account_id, category_id = excluded.category_id, kind = excluded.kind,
                amount_minor = excluded.amount_minor, currency = excluded.currency,
                description = excluded.description, frequency = excluded.frequency, starts_on = excluded.starts_on,
                ends_on = excluded.ends_on, generated_through = excluded.generated_through,
                next_date = excluded.next_date
            """,
            recurrence.recurrenceId.value,
            recurrence.userId.value,
            details.accountId.value,
            details.categoryId.value,
            details.kind.name,
            details.amount.amountMinor,
            details.amount.currency.name,
            details.description,
            details.frequency.name,
            details.startsOn,
            details.endsOn,
            recurrence.generatedThrough,
            recurrence.nextDate,
        )
    }

    override suspend fun remove(id: RecurrenceId) {
        database.execute("DELETE FROM recurrences WHERE recurrence_id = ?", id.value)
    }

    override suspend fun find(id: RecurrenceId): RecurrenceRecord? =
        database
            .query("SELECT * FROM recurrences WHERE recurrence_id = ?", id.value, read = ::recurrence)
            .singleOrNull()

    override suspend fun clear() {
        database.execute("TRUNCATE recurrences")
    }

    override suspend fun of(userId: UserId): List<RecurrenceRecord> =
        database.query(
            "SELECT * FROM recurrences WHERE user_id = ? ORDER BY next_date NULLS LAST, lower(description), recurrence_id",
            userId.value,
            read = ::recurrence,
        )

    override suspend fun usersWithDue(today: LocalDate): List<UserId> =
        database.query("SELECT DISTINCT user_id FROM recurrences WHERE next_date <= ?", today) {
            UserId(it.getString(1))
        }

    private fun recurrence(row: ResultSet) =
        RecurrenceRecord(
            RecurrenceId(row.getString("recurrence_id")),
            UserId(row.getString("user_id")),
            RecurrenceDetails(
                AccountId(row.getString("account_id")),
                CategoryId(row.getString("category_id")),
                TransactionKind.valueOf(row.getString("kind")),
                Money(row.getLong("amount_minor"), Currency.valueOf(row.getString("currency"))),
                row.getString("description"),
                Frequency.valueOf(row.getString("frequency")),
                row.getObject("starts_on", LocalDate::class.java),
                row.getObject("ends_on", LocalDate::class.java),
            ),
            row.getObject("generated_through", LocalDate::class.java),
            row.getObject("next_date", LocalDate::class.java),
        )
}
