package com.budgetbuddy.budgeting.application.port

import java.time.YearMonth

import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.domain.UserId

data class BudgetProgress(
    val categoryId: CategoryId,
    val limitMinor: Long,
    val spentMinor: Long,
) {
    /** Percentage of the limit already spent, rounded down. */
    val percentage: Int get() = (spentMinor * 100 / limitMinor).toInt()

    val level: BudgetLevel
        get() =
            when {
                spentMinor > limitMinor -> BudgetLevel.EXCEEDED
                percentage >= WARNING_PERCENTAGE -> BudgetLevel.WARNING
                else -> BudgetLevel.ON_TRACK
            }

    private companion object {
        const val WARNING_PERCENTAGE = 80
    }
}

enum class BudgetLevel {
    ON_TRACK,

    /** From 80 % of the limit. */
    WARNING,
    EXCEEDED,
}

/** Read model of the limits and of what is spent each month in each category. */
interface BudgetView {
    /** From [from] on, the limit is [limitMinor], or there is none if it is null. */
    suspend fun setLimit(
        userId: UserId,
        categoryId: CategoryId,
        from: YearMonth,
        limitMinor: Long?,
    )

    suspend fun clearLimits()

    suspend fun addCategory(
        userId: UserId,
        categoryId: CategoryId,
        kind: TransactionKind,
    )

    suspend fun removeCategory(categoryId: CategoryId)

    suspend fun clearCategories()

    /** Null if the user has no such category. */
    suspend fun kindOf(
        userId: UserId,
        categoryId: CategoryId,
    ): TransactionKind?

    suspend fun addSpent(
        userId: UserId,
        categoryId: CategoryId,
        month: YearMonth,
        deltaMinor: Long,
    )

    suspend fun clearSpent()

    /** Without the budgets of deleted categories. The nearest to its limit, or most over it, first. */
    suspend fun progress(
        userId: UserId,
        month: YearMonth,
    ): List<BudgetProgress>
}
