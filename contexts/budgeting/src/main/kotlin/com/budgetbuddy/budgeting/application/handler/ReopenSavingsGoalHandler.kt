package com.budgetbuddy.budgeting.application.handler

import com.budgetbuddy.budgeting.application.command.ReopenSavingsGoalCommand
import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.domain.repository.SavingsGoalRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

/** Handles [ReopenSavingsGoalCommand] on the savings goal it identifies. */
class ReopenSavingsGoalHandler(
    private val savingsGoalRepository: SavingsGoalRepository,
) : CommandHandler<ReopenSavingsGoalCommand, SavingsGoalError> {
    override val commandType = ReopenSavingsGoalCommand::class

    override suspend fun handle(command: ReopenSavingsGoalCommand): Outcome<SavingsGoalError, Unit> {
        val goal =
            savingsGoalRepository.loadOwned(command.savingsGoalId, command.userId)
                ?: return Outcome.Failure(SavingsGoalError.NotFound)
        return goal.reopen().map { savingsGoalRepository.save(goal) }
    }
}
