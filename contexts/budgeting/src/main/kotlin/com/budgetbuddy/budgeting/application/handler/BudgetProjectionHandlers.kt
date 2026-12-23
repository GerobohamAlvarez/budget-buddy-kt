package com.budgetbuddy.budgeting.application.handler

import java.time.YearMonth

import com.budgetbuddy.budgeting.application.port.BudgetView
import com.budgetbuddy.budgeting.events.BudgetEvent
import com.budgetbuddy.budgeting.events.BudgetRemoved
import com.budgetbuddy.budgeting.events.BudgetSet
import com.budgetbuddy.ledger.events.CategoryCreated
import com.budgetbuddy.ledger.events.CategoryDeleted
import com.budgetbuddy.ledger.events.CategoryEvent
import com.budgetbuddy.ledger.events.TransactionDeleted
import com.budgetbuddy.ledger.events.TransactionDetails
import com.budgetbuddy.ledger.events.TransactionEvent
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.ledger.events.TransactionRecorded
import com.budgetbuddy.ledger.events.TransactionRestored
import com.budgetbuddy.ledger.events.TransactionStatus
import com.budgetbuddy.ledger.events.TransactionUpdated
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.domain.UserId

class BudgetProjectionHandler(
    private val view: BudgetView,
) : Projection<BudgetEvent> {
    override val name = "budgeting.budgets"
    override val eventType = BudgetEvent::class

    override suspend fun reset() = view.clearLimits()

    override suspend fun handle(event: BudgetEvent) {
        val (from, limit) =
            when (event) {
                is BudgetSet -> event.from to event.limit.amountMinor
                is BudgetRemoved -> event.from to null
            }
        view.setLimit(event.userId, event.categoryId, YearMonth.from(from), limit)
    }
}

class BudgetCategoryProjectionHandler(
    private val view: BudgetView,
) : Projection<CategoryEvent> {
    override val name = "budgeting.categories"
    override val eventType = CategoryEvent::class

    override suspend fun reset() = view.clearCategories()

    override suspend fun handle(event: CategoryEvent) {
        when (event) {
            is CategoryCreated -> {
                view.addCategory(event.userId, event.categoryId, event.kind)
            }

            is CategoryDeleted -> {
                view.removeCategory(event.categoryId)
            }

            else -> {}
        }
    }
}

/** Adds up the paid expenses of each month. */
class SpendingProjectionHandler(
    private val view: BudgetView,
) : Projection<TransactionEvent> {
    override val name = "budgeting.spending"
    override val eventType = TransactionEvent::class

    override suspend fun reset() = view.clearSpent()

    override suspend fun handle(event: TransactionEvent) {
        when (event) {
            is TransactionRecorded -> {
                add(event.userId, event.details, 1)
            }

            is TransactionUpdated -> {
                add(event.userId, event.previous, -1)
                add(event.userId, event.details, 1)
            }

            is TransactionDeleted -> {
                add(event.userId, event.details, -1)
            }

            is TransactionRestored -> {
                add(event.userId, event.details, 1)
            }
        }
    }

    private suspend fun add(
        userId: UserId,
        details: TransactionDetails,
        sign: Int,
    ) {
        if (details.kind != TransactionKind.EXPENSE || details.status != TransactionStatus.PAID) return
        view.addSpent(userId, details.categoryId, YearMonth.from(details.date), sign * details.amount.amountMinor)
    }
}
