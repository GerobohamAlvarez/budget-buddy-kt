package com.budgetbuddy.budgeting.application.handler

import java.time.Clock
import java.time.LocalDate

import com.budgetbuddy.budgeting.application.command.RemoveBudgetCommand
import com.budgetbuddy.budgeting.application.command.SetBudgetCommand
import com.budgetbuddy.budgeting.application.port.BudgetProgress
import com.budgetbuddy.budgeting.application.port.BudgetView
import com.budgetbuddy.budgeting.application.query.GetBudgetProgressQuery
import com.budgetbuddy.budgeting.domain.aggregate.Budget
import com.budgetbuddy.budgeting.domain.aggregate.BudgetError
import com.budgetbuddy.budgeting.domain.repository.BudgetRepository
import com.budgetbuddy.ledger.events.CategoryDeleted
import com.budgetbuddy.ledger.events.TransactionKind
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

class SetBudgetHandler(
    private val budgets: BudgetRepository,
    private val view: BudgetView,
    private val clock: Clock,
) : CommandHandler<SetBudgetCommand, BudgetError> {
    override val commandType = SetBudgetCommand::class

    override suspend fun handle(command: SetBudgetCommand): Outcome<BudgetError, Unit> {
        val today = LocalDate.now(clock)
        when (view.kindOf(command.userId, command.categoryId)) {
            null -> {
                return Outcome.Failure(BudgetError.CategoryNotFound)
            }

            TransactionKind.INCOME -> {
                return Outcome.Failure(BudgetError.NotAnExpense)
            }

            TransactionKind.EXPENSE -> {}
        }
        val budget = budgets.load(Budget.idOf(command.categoryId))
        return if (budget == null) {
            Budget
                .create(command.userId, command.categoryId, command.limit, today)
                .map { budgets.save(it) }
        } else {
            budget.change(command.limit, today).map { budgets.save(budget) }
        }
    }
}

class RemoveBudgetHandler(
    private val budgets: BudgetRepository,
    private val view: BudgetView,
    private val clock: Clock,
) : CommandHandler<RemoveBudgetCommand, BudgetError> {
    override val commandType = RemoveBudgetCommand::class

    override suspend fun handle(command: RemoveBudgetCommand): Outcome<BudgetError, Unit> {
        val budget =
            budgets
                .load(Budget.idOf(command.categoryId))
                ?.takeIf { view.kindOf(command.userId, command.categoryId) != null }
                ?: return Outcome.Failure(BudgetError.NotFound)
        return budget.remove(LocalDate.now(clock)).map { budgets.save(budget) }
    }
}

/** A deleted category takes its budget with it. */
class DeletedCategoryHandler(
    private val budgets: BudgetRepository,
    private val clock: Clock,
) : EventHandler<CategoryDeleted> {
    override val eventType = CategoryDeleted::class

    override suspend fun handle(event: CategoryDeleted) {
        val budget = budgets.load(Budget.idOf(event.categoryId)) ?: return
        budget.remove(LocalDate.now(clock)).map { budgets.save(budget) }
    }
}

class GetBudgetProgressHandler(
    private val view: BudgetView,
) : QueryHandler<GetBudgetProgressQuery, List<BudgetProgress>> {
    override val queryType = GetBudgetProgressQuery::class

    override suspend fun handle(query: GetBudgetProgressQuery) = view.progress(query.userId, query.month)
}
