package com.budgetbuddy.app.persistence

import java.time.YearMonth

import com.budgetbuddy.budgeting.application.port.BudgetProgress
import com.budgetbuddy.budgeting.application.port.BudgetView
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.domain.UserId

class JdbcBudgetView(
    private val database: Database,
) : BudgetView {
    override suspend fun setLimit(
        userId: UserId,
        categoryId: CategoryId,
        from: YearMonth,
        limitMinor: Long?,
    ) {
        database.execute(
            """
            INSERT INTO budget_limits (category_id, from_month, user_id, limit_minor) VALUES (?, ?, ?, ?)
            ON CONFLICT (category_id, from_month) DO UPDATE SET limit_minor = excluded.limit_minor
            """,
            categoryId.value,
            from.atDay(1),
            userId.value,
            limitMinor,
        )
    }

    override suspend fun clearLimits() {
        database.execute("TRUNCATE budget_limits")
    }

    override suspend fun addCategory(
        userId: UserId,
        categoryId: CategoryId,
        kind: TransactionKind,
    ) {
        database.execute(
            "INSERT INTO budget_categories (category_id, user_id, kind) VALUES (?, ?, ?)",
            categoryId.value,
            userId.value,
            kind.name,
        )
    }

    override suspend fun removeCategory(categoryId: CategoryId) {
        database.execute("DELETE FROM budget_categories WHERE category_id = ?", categoryId.value)
    }

    override suspend fun clearCategories() {
        database.execute("TRUNCATE budget_categories")
    }

    override suspend fun kindOf(
        userId: UserId,
        categoryId: CategoryId,
    ): TransactionKind? =
        database
            .query(
                "SELECT kind FROM budget_categories WHERE category_id = ? AND user_id = ?",
                categoryId.value,
                userId.value,
            ) { TransactionKind.valueOf(it.getString(1)) }
            .singleOrNull()

    override suspend fun addSpent(
        userId: UserId,
        categoryId: CategoryId,
        month: YearMonth,
        deltaMinor: Long,
    ) {
        database.execute(
            """
            INSERT INTO budget_spending (category_id, month, spent_minor) VALUES (?, ?, ?)
            ON CONFLICT (category_id, month) DO UPDATE SET
                spent_minor = budget_spending.spent_minor + excluded.spent_minor
            """,
            categoryId.value,
            month.atDay(1),
            deltaMinor,
        )
    }

    override suspend fun clearSpent() {
        database.execute("TRUNCATE budget_spending")
    }

    override suspend fun progress(
        userId: UserId,
        month: YearMonth,
    ): List<BudgetProgress> =
        database.query(
            """
            SELECT l.category_id, l.limit_minor, coalesce(s.spent_minor, 0)
            FROM (
                SELECT DISTINCT ON (category_id) * FROM budget_limits
                WHERE user_id = ? AND from_month <= ? ORDER BY category_id, from_month DESC
            ) l
            JOIN budget_categories c ON c.category_id = l.category_id
            LEFT JOIN budget_spending s ON s.category_id = l.category_id AND s.month = ?
            WHERE l.limit_minor IS NOT NULL
            ORDER BY coalesce(s.spent_minor, 0)::NUMERIC / l.limit_minor DESC, l.category_id
            """,
            userId.value,
            month.atDay(1),
            month.atDay(1),
        ) { BudgetProgress(CategoryId(it.getString(1)), it.getLong(2), it.getLong(3)) }
}
