package com.budgetbuddy.app.persistence

import java.sql.ResultSet
import java.time.LocalDate

import com.budgetbuddy.investments.events.FundChanged
import com.budgetbuddy.investments.events.FundCreated
import com.budgetbuddy.investments.events.FundEvent
import com.budgetbuddy.investments.events.FundId
import com.budgetbuddy.investments.events.OrderCorrected
import com.budgetbuddy.investments.events.OrderDeleted
import com.budgetbuddy.investments.events.OrderDetails
import com.budgetbuddy.investments.events.OrderId
import com.budgetbuddy.investments.events.OrderRecorded
import com.budgetbuddy.investments.events.OrderSide
import com.budgetbuddy.investments.events.PriceDeleted
import com.budgetbuddy.investments.events.PricesLoaded
import com.budgetbuddy.ledger.application.port.AccountRef
import com.budgetbuddy.ledger.application.port.AccountView
import com.budgetbuddy.ledger.application.port.CategoryView
import com.budgetbuddy.ledger.application.port.DayTotal
import com.budgetbuddy.ledger.application.port.LedgerView
import com.budgetbuddy.ledger.application.port.MovementFilter
import com.budgetbuddy.ledger.application.port.MovementKey
import com.budgetbuddy.ledger.application.port.MovementKind
import com.budgetbuddy.ledger.application.port.MovementPage
import com.budgetbuddy.ledger.application.port.MovementView
import com.budgetbuddy.ledger.events.AccountArchived
import com.budgetbuddy.ledger.events.AccountEvent
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.ledger.events.AccountOpened
import com.budgetbuddy.ledger.events.AccountRenamed
import com.budgetbuddy.ledger.events.AccountRestored
import com.budgetbuddy.ledger.events.AccountType
import com.budgetbuddy.ledger.events.CategoryColorChanged
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryDeleted
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.CategoryIcon
import com.budgetbuddy.ledger.events.CategoryIconChanged
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.CategoryRenamed
import com.budgetbuddy.ledger.events.OpeningBalanceChanged
import com.budgetbuddy.ledger.events.StatementLine
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionOrigin
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionRestored
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.ledger.events.TransferDeleted
import com.budgetbuddy.ledger.events.TransferDetails
import com.budgetbuddy.ledger.events.TransferEvent
import com.budgetbuddy.ledger.events.TransferId
import com.budgetbuddy.ledger.events.TransferRecorded
import com.budgetbuddy.ledger.events.TransferRestored
import com.budgetbuddy.ledger.events.TransferUpdated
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

            is AccountArchived -> {
                setArchived(event.accountId, true)
            }

            is AccountRestored -> {
                setArchived(event.accountId, false)
            }

            is AccountRenamed -> {
                database.execute("UPDATE accounts SET name = ? WHERE account_id = ?", event.name, event.accountId.value)
            }

            is OpeningBalanceChanged -> {
                database.execute(
                    "UPDATE accounts SET opening_minor = ? WHERE account_id = ?",
                    event.openingBalance.amountMinor,
                    event.accountId.value,
                )
            }
        }
    }

    private suspend fun setArchived(
        id: AccountId,
        archived: Boolean,
    ) {
        database.execute("UPDATE accounts SET archived = ? WHERE account_id = ?", archived, id.value)
    }

    override suspend fun apply(event: CategoryEvent) {
        val id = event.categoryId.value
        when (event) {
            is CategoryCreated -> {
                database.execute(
                    "INSERT INTO categories (category_id, user_id, name, kind, color, icon) " +
                        "VALUES (?, ?, ?, ?, ?, ?)",
                    id,
                    event.userId.value,
                    event.name,
                    event.kind.name,
                    event.color.hex,
                    (event.icon ?: CategoryIcon.OTHER).name,
                )
            }

            is CategoryRenamed -> {
                database.execute("UPDATE categories SET name = ? WHERE category_id = ?", event.name, id)
            }

            is CategoryDeleted -> {
                database.execute("DELETE FROM categories WHERE category_id = ?", id)
            }

            is CategoryColorChanged -> {
                database.execute("UPDATE categories SET color = ? WHERE category_id = ?", event.color.hex, id)
            }

            is CategoryIconChanged -> {
                database.execute("UPDATE categories SET icon = ? WHERE category_id = ?", event.icon.name, id)
            }
        }
    }

    override suspend fun apply(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> {
                save(event, event.details)
                event.statementLine?.let { save(it, event.transactionId.value, false, event.replaced?.value) }
                saveSource(event.transactionId, event.origin, event.splitFrom)
            }

            is TransactionRestored -> {
                save(event, event.details)
                saveSource(event.transactionId, event.origin, event.splitFrom)
            }

            is TransactionUpdated -> {
                save(event, event.details)
            }

            is TransactionDeleted -> {
                database.execute("DELETE FROM transactions WHERE transaction_id = ?", event.transactionId.value)
            }
        }
    }

    private suspend fun saveSource(
        id: TransactionId,
        origin: TransactionOrigin,
        splitFrom: TransactionId?,
    ) {
        if (origin == TransactionOrigin.MANUAL && splitFrom == null) return
        database.execute(
            "UPDATE transactions SET origin = ?, split_from = ? WHERE transaction_id = ?",
            origin.name,
            splitFrom?.value,
            id.value,
        )
    }

    private suspend fun save(
        event: TransactionEvent,
        details: TransactionDetails,
    ) {
        database.execute(
            """
            INSERT INTO transactions (transaction_id, user_id, account_id, category_id, kind, amount_minor, date,
                description, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (transaction_id) DO UPDATE SET
                account_id = excluded.account_id, category_id = excluded.category_id, kind = excluded.kind,
                amount_minor = excluded.amount_minor, date = excluded.date, description = excluded.description,
                status = excluded.status
            """,
            event.transactionId.value,
            event.userId.value,
            details.accountId.value,
            details.categoryId.value,
            details.kind.name,
            details.amount.amountMinor,
            details.date,
            details.description,
            details.status.name,
        )
    }

    override suspend fun apply(event: TransferEvent) {
        when (event) {
            is TransferRecorded -> {
                save(event, event.details)
                event.statementLine?.let { save(it, event.transferId.value, true, event.replaced?.value) }
            }

            is TransferUpdated -> {
                save(event, event.details)
            }

            is TransferRestored -> {
                save(event, event.details)
            }

            is TransferDeleted -> {
                database.execute("DELETE FROM transfers WHERE transfer_id = ?", event.transferId.value)
            }
        }
    }

    private suspend fun save(
        event: TransferEvent,
        details: TransferDetails,
    ) {
        database.execute(
            """
            INSERT INTO transfers (transfer_id, user_id, from_account_id, to_account_id, amount_minor, date, description)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (transfer_id) DO UPDATE SET
                from_account_id = excluded.from_account_id, to_account_id = excluded.to_account_id,
                amount_minor = excluded.amount_minor, date = excluded.date, description = excluded.description
            """,
            event.transferId.value,
            event.userId.value,
            details.fromAccountId.value,
            details.toAccountId.value,
            details.amount.amountMinor,
            details.date,
            details.description,
        )
    }

    private suspend fun save(
        line: StatementLine,
        movementId: String,
        isTransfer: Boolean,
        replaced: String?,
    ) {
        database.execute(
            "INSERT INTO statement_lines (movement_id, is_transfer, account_id, date, signed_minor, description, " +
                "replaces) VALUES (?, ?, ?, ?, ?, ?, ?)",
            movementId,
            isTransfer,
            line.accountId.value,
            line.date,
            line.signedMinor,
            line.description,
            replaced,
        )
    }

    override suspend fun apply(event: FundEvent) {
        when (event) {
            is FundCreated -> {
                saveName(event.fundId, event.details.name)
            }

            is FundChanged -> {
                saveName(event.fundId, event.details.name)
            }

            is OrderRecorded -> {
                save(event, event.orderId, event.accountId, event.details)
            }

            is OrderCorrected -> {
                save(event, event.orderId, event.accountId, event.details)
            }

            is OrderDeleted -> {
                database.execute("DELETE FROM account_orders WHERE order_id = ?", event.orderId.value)
            }

            is PricesLoaded, is PriceDeleted -> {}
        }
    }

    private suspend fun saveName(
        id: FundId,
        name: String,
    ) {
        database.execute(
            "INSERT INTO account_order_funds (fund_id, name) VALUES (?, ?) " +
                "ON CONFLICT (fund_id) DO UPDATE SET name = excluded.name",
            id.value,
            name,
        )
    }

    private suspend fun save(
        event: FundEvent,
        id: OrderId,
        accountId: AccountId,
        details: OrderDetails,
    ) {
        database.execute(
            """
            INSERT INTO account_orders (order_id, user_id, account_id, fund_id, kind, amount_minor, date)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (order_id) DO UPDATE SET
                kind = excluded.kind, amount_minor = excluded.amount_minor, date = excluded.date
            """,
            id.value,
            event.userId.value,
            accountId.value,
            event.fundId.value,
            details.side.name,
            details.amount.amountMinor,
            details.date,
        )
    }

    override suspend fun clearOrders() {
        database.execute("TRUNCATE account_orders, account_order_funds")
    }

    override suspend fun clearAccounts() {
        database.execute("TRUNCATE accounts")
    }

    override suspend fun clearCategories() {
        database.execute("TRUNCATE categories")
    }

    override suspend fun clearTransactions() {
        database.execute("TRUNCATE transactions")
        database.execute("DELETE FROM statement_lines WHERE NOT is_transfer")
    }

    override suspend fun clearTransfers() {
        database.execute("TRUNCATE transfers")
        database.execute("DELETE FROM statement_lines WHERE is_transfer")
    }

    override suspend fun accounts(userId: UserId): List<AccountView> =
        database.query(
            """
            SELECT a.*, a.opening_minor + coalesce((
                SELECT sum(m.signed_minor) FROM account_moves m
                WHERE m.account_id = a.account_id AND m.status = 'PAID'
            ), 0) AS balance_minor
            FROM accounts a WHERE a.user_id = ? ORDER BY a.archived, lower(a.name), a.account_id
            """,
            userId.value,
        ) { row ->
            AccountView(
                AccountId(row.getString("account_id")),
                row.getString("name"),
                AccountType.valueOf(row.getString("type")),
                row.getLong("balance_minor"),
                row.getBoolean("archived"),
                row.getLong("opening_minor"),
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

    override suspend fun transactionCounts(userId: UserId): Map<CategoryId, Int> =
        database
            .query(
                "SELECT category_id, count(*) FROM transactions WHERE user_id = ? GROUP BY category_id",
                userId.value,
            ) { CategoryId(it.getString(1)) to it.getInt(2) }
            .toMap()

    override suspend fun transactionsOf(
        userId: UserId,
        categoryId: CategoryId,
    ): List<TransactionId> =
        database.query(
            "SELECT transaction_id FROM transactions WHERE user_id = ? AND category_id = ? ORDER BY number",
            userId.value,
            categoryId.value,
        ) { TransactionId(it.getString(1)) }

    override suspend fun statementLines(
        accountId: AccountId,
        from: LocalDate,
        to: LocalDate,
    ): List<StatementLine> =
        database.query(
            """
            SELECT l.date, l.signed_minor, l.description FROM statement_lines l
            WHERE l.account_id = ? AND l.date BETWEEN ? AND ?
                AND NOT EXISTS (SELECT 1 FROM statement_lines n WHERE n.replaces = l.movement_id)
            """,
            accountId.value,
            from,
            to,
        ) { StatementLine(accountId, it.getObject(1, LocalDate::class.java), it.getLong(2), it.getString(3)) }

    override suspend fun keysOf(
        accountId: AccountId,
        from: LocalDate,
        to: LocalDate,
    ): List<MovementKey> =
        database.query(
            """
            SELECT m.date, sum(m.signed_minor)::BIGINT FROM account_moves m
            WHERE m.account_id = ? AND m.date BETWEEN ? AND ? AND NOT EXISTS (
                SELECT 1 FROM statement_lines l WHERE l.movement_id = m.move_id AND l.account_id = m.account_id
            )
            GROUP BY m.move_id, m.date
            """,
            accountId.value,
            from,
            to,
        ) { MovementKey(it.getObject(1, LocalDate::class.java), it.getLong(2)) }

    override suspend fun movements(
        userId: UserId,
        filter: MovementFilter,
        limit: Int,
        offset: Int,
    ): MovementPage {
        val where =
            Conditions("m.user_id = ?", userId.value)
                .and("m.date >= ?", filter.month?.atDay(1))
                .and("m.date <= ?", filter.month?.atEndOfMonth())
                .and("m.date >= ?", filter.from)
                .and("m.date <= ?", filter.to)
                .and("? IN (m.account_id, m.to_account_id)", filter.accountId?.value)
                .and("m.category_id = ?", filter.categoryId?.value)
                .and("m.kind = ?", filter.kind?.name)
                .and("m.origin = ?", filter.origin?.name)
                .and("m.status = ?", filter.status?.name)
                .and("strpos(lower(m.description), lower(?)) > 0", filter.text?.trim()?.ifEmpty { null })
        val totals =
            database
                .query(
                    """
                    SELECT count(*),
                        coalesce(sum(m.amount_minor) FILTER (WHERE m.kind = 'INCOME' AND m.status = 'PAID'), 0),
                        coalesce(sum(m.amount_minor) FILTER (WHERE m.kind = 'EXPENSE' AND m.status = 'PAID'), 0)
                    FROM movements m WHERE ${where.sql}
                    """,
                    *where.parameters,
                ) { MovementPage(emptyList(), it.getInt(1), it.getLong(2), it.getLong(3)) }
                .single()
        val items =
            database.query(
                """
                $SELECT_MOVEMENT
                WHERE ${where.sql} ORDER BY m.date DESC, m.number DESC LIMIT ? OFFSET ?
                """,
                *where.parameters,
                limit,
                offset,
                read = ::movement,
            )
        return totals.copy(items = items, days = days(where, items))
    }

    private suspend fun days(
        where: Conditions,
        items: List<MovementView>,
    ): List<DayTotal> {
        if (items.isEmpty()) return emptyList()
        val shown = where.and("m.date >= ?", items.last().date).and("m.date <= ?", items.first().date)
        return database.query(
            """
            SELECT m.date, coalesce(sum(CASE m.kind WHEN 'INCOME' THEN m.amount_minor ELSE -m.amount_minor END)
                FILTER (WHERE m.kind IN ('INCOME', 'EXPENSE') AND m.status = 'PAID'), 0)
            FROM movements m WHERE ${shown.sql} GROUP BY m.date ORDER BY m.date DESC
            """,
            *shown.parameters,
        ) { DayTotal(it.getObject(1, LocalDate::class.java), it.getLong(2)) }
    }

    override suspend fun transaction(
        userId: UserId,
        id: TransactionId,
    ): MovementView? =
        database
            .query(
                "$SELECT_MOVEMENT WHERE m.user_id = ? AND m.id = ? AND m.kind IN ('INCOME', 'EXPENSE')",
                userId.value,
                id.value,
                read = ::movement,
            ).singleOrNull()

    override suspend fun transfer(
        userId: UserId,
        id: TransferId,
    ): MovementView? =
        database
            .query(
                "$SELECT_MOVEMENT WHERE m.user_id = ? AND m.id = ? AND m.kind = 'TRANSFER'",
                userId.value,
                id.value,
                read = ::movement,
            ).singleOrNull()

    private fun movement(row: ResultSet): MovementView {
        val kind = MovementKind.valueOf(row.getString("kind"))
        val isTransfer = kind == MovementKind.TRANSFER
        return MovementView(
            row.getString("id"),
            kind,
            AccountRef(AccountId(row.getString("account_id")), row.getString("account_name")),
            if (isTransfer) {
                AccountRef(AccountId(row.getString("to_account_id")), row.getString("to_account_name"))
            } else {
                null
            },
            if (row.getString("category_id") == null) null else category(row),
            row.getLong("amount_minor"),
            row.getObject("date", LocalDate::class.java),
            row.getString("description"),
            TransactionStatus.valueOf(row.getString("status")),
            TransactionOrigin.valueOf(row.getString("origin")),
            row.getBoolean("is_part"),
        )
    }

    private fun category(row: ResultSet) =
        CategoryView(
            CategoryId(row.getString("category_id")),
            row.getString("name"),
            TransactionKind.valueOf(row.getString("kind")),
            row.getString("color"),
            CategoryIcon.valueOf(row.getString("icon")),
        )
}

private const val SELECT_MOVEMENT =
    """
    SELECT m.*, a.name AS account_name, b.name AS to_account_name, c.name, c.color, c.icon
    FROM movements m
    JOIN accounts a ON a.account_id = m.account_id
    LEFT JOIN accounts b ON b.account_id = m.to_account_id
    LEFT JOIN categories c ON c.category_id = m.category_id
    """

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
