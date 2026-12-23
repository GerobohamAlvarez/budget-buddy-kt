package com.budgetbuddy.budgeting.domain.aggregate

import java.time.LocalDate

import com.budgetbuddy.budgeting.events.BudgetEvent
import com.budgetbuddy.budgeting.events.BudgetId
import com.budgetbuddy.budgeting.events.BudgetRemoved
import com.budgetbuddy.budgeting.events.BudgetSet
import com.budgetbuddy.ledger.events.CategoryId
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId

// kordon:imports

/** The monthly limit of a category. Each category has at most one, so its id is the one of the category. */
class Budget private constructor() : AggregateRoot<BudgetId, BudgetEvent>() {
    override lateinit var id: BudgetId
        private set
    private lateinit var userId: UserId
    private lateinit var categoryId: CategoryId

    /** Null if it was removed. */
    private var limit: Money? = null

    companion object {
        const val MAX_LIMIT_MINOR = 100_000_000_000_00L

        fun idOf(categoryId: CategoryId): BudgetId = BudgetId(categoryId.value)

        /** The first budget of a category, from the month of [today] on. */
        fun create(
            userId: UserId,
            categoryId: CategoryId,
            limit: Money,
            today: LocalDate,
        ): Outcome<BudgetError, Budget> {
            if (!isValid(limit)) return Outcome.Failure(BudgetError.InvalidAmount)
            val budget = Budget()
            budget.record(BudgetSet(idOf(categoryId), userId, categoryId, limit, today.withDayOfMonth(1)))
            return Outcome.Success(budget)
        }

        fun rebuild(history: List<BudgetEvent>): Budget {
            val budget = Budget()
            budget.loadFromHistory(history)
            return budget
        }

        private fun isValid(limit: Money) = limit.amountMinor in 1..MAX_LIMIT_MINOR
    }

    /** The past months keep the limit they had. */
    fun change(
        newLimit: Money,
        today: LocalDate,
    ): Outcome<BudgetError, Unit> {
        if (!isValid(newLimit)) return Outcome.Failure(BudgetError.InvalidAmount)
        if (newLimit != limit) record(BudgetSet(id, userId, categoryId, newLimit, today.withDayOfMonth(1)))
        return Outcome.Success(Unit)
    }

    fun remove(today: LocalDate): Outcome<BudgetError, Unit> {
        if (limit == null) return Outcome.Failure(BudgetError.NotFound)
        record(BudgetRemoved(id, userId, categoryId, today.withDayOfMonth(1)))
        return Outcome.Success(Unit)
    }

    override fun apply(event: BudgetEvent) {
        when (event) {
            is BudgetSet -> {
                id = event.budgetId
                userId = event.userId
                categoryId = event.categoryId
                limit = event.limit
            }

            is BudgetRemoved -> {
                limit = null
            }
            // kordon:apply
        }
    }
}
