package com.budgetbuddy.app.persistence

import java.sql.ResultSet
import java.time.LocalDate

import com.budgetbuddy.ledger.application.port.AccountRef
import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.TransactionFilter
import com.budgetbuddy.ledger.application.port.TransactionPage
import com.budgetbuddy.ledger.application.port.TransactionView
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategoryColorChanged
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.CategoryRenamed
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcLedgerView(
    private val database: Database,
) : LedgerView {
    override suspend fun apply(event: AccountEvent) {
        when (event) {
            is AccountOpened -> {
                database.execute(
                    "INSERT INTO accounts (account_id, user_id, name, type, opening_minor, opened_on) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                    event.accountId.value,
                    event.userId.value,
                    event.name,
                    event.type.name,
                    event.openingBalance.amountMinor,
                    event.openedOn,
                )
            }

            is AccountRenamed -> {
                database.execute("UPDATE accounts SET name = ? WHERE account_id = ?", event.name, event.accountId.value)
            }
        }
    }

    override suspend fun apply(event: CategoryEvent) {
        val id = event.categoryId.value
        when (event) {
            is CategoryCreated -> {
                database.execute(
                    "INSERT INTO categories (category_id, user_id, name, kind, color) VALUES (?, ?, ?, ?, ?)",
                    id,
                    event.userId.value,
                    event.name,
                    event.kind.name,
                    event.color.hex,
                )
            }

            is CategoryRenamed -> {
                database.execute("UPDATE categories SET name = ? WHERE category_id = ?", event.name, id)
            }

            is CategoryColorChanged -> {
                database.execute("UPDATE categories SET color = ? WHERE category_id = ?", event.color.hex, id)
            }
        }
    }

    override suspend fun apply(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> {
                save(event, event.details)
            }

            is TransactionUpdated -> {
                save(event, event.details)
            }

            is TransactionDeleted -> {
                database.execute("DELETE FROM transactions WHERE transaction_id = ?", event.transactionId.value)
            }
        }
    }

    private suspend fun save(
        event: TransactionEvent,
        details: TransactionDetails,
    ) {
        database.execute(
            """
            INSERT INTO transactions (transaction_id, user_id, account_id, category_id, kind, amount_minor, date,
                description)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (transaction_id) DO UPDATE SET
                account_id = excluded.account_id, category_id = excluded.category_id, kind = excluded.kind,
                amount_minor = excluded.amount_minor, date = excluded.date, description = excluded.description
            """,
            event.transactionId.value,
            event.userId.value,
            details.accountId.value,
            details.categoryId.value,
            details.kind.name,
            details.amount.amountMinor,
            details.date,
            details.description,
        )
    }

    override suspend fun clearAccounts() {
        database.execute("TRUNCATE accounts")
    }

    override suspend fun clearCategories() {
        database.execute("TRUNCATE categories")
    }

    override suspend fun clearTransactions() {
        database.execute("TRUNCATE transactions")
    }

    override suspend fun accounts(userId: UserId): List<AccountView> =
        database.query(
            """
            SELECT a.*, a.opening_minor + coalesce((
                SELECT sum(CASE t.kind WHEN 'INCOME' THEN t.amount_minor ELSE -t.amount_minor END)
                FROM transactions t WHERE t.account_id = a.account_id
            ), 0) AS balance_minor
            FROM accounts a WHERE a.user_id = ? ORDER BY lower(a.name), a.account_id
            """,
            userId.value,
        ) { row ->
            AccountView(
                AccountId(row.getString("account_id")),
                row.getString("name"),
                AccountType.valueOf(row.getString("type")),
                row.getLong("balance_minor"),
            )
        }

    override suspend fun categories(
        userId: UserId,
        kind: TransactionKind?,
    ): List<CategoryView> {
        val where = Conditions("user_id = ?", userId.value).and("kind = ?", kind?.name)
        return database.query(
            "SELECT * FROM categories WHERE ${where.sql} ORDER BY lower(name), category_id",
            *where.parameters,
            read = ::category,
        )
    }

    override suspend fun transactions(
        userId: UserId,
        filter: TransactionFilter,
        limit: Int,
        offset: Int,
    ): TransactionPage {
        val where =
            Conditions("t.user_id = ?", userId.value)
                .and("t.date >= ?", filter.month?.atDay(1))
                .and("t.date <= ?", filter.month?.atEndOfMonth())
                .and("t.account_id = ?", filter.accountId?.value)
                .and("t.category_id = ?", filter.categoryId?.value)
                .and("t.kind = ?", filter.kind?.name)
                .and("strpos(lower(t.description), lower(?)) > 0", filter.text?.trim()?.ifEmpty { null })
        val totals =
            database
                .query(
                    """
                    SELECT count(*), coalesce(sum(t.amount_minor) FILTER (WHERE t.kind = 'INCOME'), 0),
                        coalesce(sum(t.amount_minor) FILTER (WHERE t.kind = 'EXPENSE'), 0)
                    FROM transactions t WHERE ${where.sql}
                    """,
                    *where.parameters,
                ) { TransactionPage(emptyList(), it.getInt(1), it.getLong(2), it.getLong(3)) }
                .single()
        val items =
            database.query(
                """
                SELECT t.*, a.name AS account_name, c.name, c.color
                FROM transactions t
                JOIN accounts a ON a.account_id = t.account_id
                JOIN categories c ON c.category_id = t.category_id
                WHERE ${where.sql} ORDER BY t.date DESC, t.number DESC LIMIT ? OFFSET ?
                """,
                *where.parameters,
                limit,
                offset,
            ) { row ->
                TransactionView(
                    TransactionId(row.getString("transaction_id")),
                    AccountRef(AccountId(row.getString("account_id")), row.getString("account_name")),
                    category(row),
                    row.getLong("amount_minor"),
                    row.getObject("date", LocalDate::class.java),
                    row.getString("description"),
                )
            }
        return totals.copy(items = items)
    }

    private fun category(row: ResultSet) =
        CategoryView(
            CategoryId(row.getString("category_id")),
            row.getString("name"),
            TransactionKind.valueOf(row.getString("kind")),
            row.getString("color"),
        )
}

/** Conditions of a WHERE joined with AND; one with a null value is left out. */
internal class Conditions(
    val sql: String,
    vararg val parameters: Any?,
) {
    fun and(
        condition: String,
        value: Any?,
    ): Conditions = if (value == null) this else Conditions("$sql AND $condition", *parameters, value)
}
