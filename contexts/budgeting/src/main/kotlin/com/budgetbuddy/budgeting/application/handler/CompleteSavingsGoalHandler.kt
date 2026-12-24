package com.budgetbuddy.budgeting.application.handler

import java.time.Clock
import java.time.LocalDate

import com.budgetbuddy.budgeting.application.command.CompleteSavingsGoalCommand
import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.domain.repository.SavingsGoalRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.map

/** Handles [CompleteSavingsGoalCommand] on the savings goal it identifies. */
class CompleteSavingsGoalHandler(
    private val savingsGoalRepository: SavingsGoalRepository,
    private val clock: Clock,
) : CommandHandler<CompleteSavingsGoalCommand, SavingsGoalError> {
    override val commandType = CompleteSavingsGoalCommand::class

    override suspend fun handle(command: CompleteSavingsGoalCommand): Outcome<SavingsGoalError, Unit> {
        val goal =
            savingsGoalRepository.loadOwned(command.savingsGoalId, command.userId)
                ?: return Outcome.Failure(SavingsGoalError.NotFound)
        return goal.complete(command.saved, LocalDate.now(clock)).map { savingsGoalRepository.save(goal) }
    }
}
