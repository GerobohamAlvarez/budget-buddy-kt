package com.budgetbuddy.budgeting

import java.time.YearMonth

import com.budgetbuddy.budgeting.application.port.BudgetProgress
import com.budgetbuddy.budgeting.application.port.BudgetView
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.UserId

/** [BudgetView] in memory, to test the context without a database. */
class InMemoryBudgetView : BudgetView {
    private val limits = mutableMapOf<Pair<UserId, CategoryId>, java.util.TreeMap<YearMonth, Long?>>()
    private val categories = mutableMapOf<CategoryId, Pair<UserId, TransactionKind>>()
    private val spent = mutableMapOf<Pair<CategoryId, YearMonth>, Long>()

    override suspend fun setLimit(
        userId: UserId,
        categoryId: CategoryId,
        from: YearMonth,
        limitMinor: Long?,
    ) {
        limits.getOrPut(userId to categoryId) { java.util.TreeMap() }[from] = limitMinor
    }

    override suspend fun clearLimits() = limits.clear()

    override suspend fun addCategory(
        userId: UserId,
        categoryId: CategoryId,
        kind: TransactionKind,
    ) {
        categories[categoryId] = userId to kind
    }

    override suspend fun removeCategory(categoryId: CategoryId) {
        categories -= categoryId
    }

    override suspend fun clearCategories() = categories.clear()

    override suspend fun kindOf(
        userId: UserId,
        categoryId: CategoryId,
    ) = categories[categoryId]?.takeIf { it.first == userId }?.second

    override suspend fun addSpent(
        userId: UserId,
        categoryId: CategoryId,
        month: YearMonth,
        deltaMinor: Long,
    ) {
        spent.merge(categoryId to month, deltaMinor, Long::plus)
    }

    override suspend fun clearSpent() = spent.clear()

    override suspend fun progress(
        userId: UserId,
        month: YearMonth,
    ): List<BudgetProgress> =
        limits
            .filterKeys { it.first == userId && it.second in categories }
            .mapNotNull { (key, byMonth) ->
                byMonth.floorEntry(month)?.value?.let {
                    BudgetProgress(key.second, it, spent[key.second to month] ?: 0)
                }
            }.sortedByDescending { it.spentMinor.toDouble() / it.limitMinor }
}
