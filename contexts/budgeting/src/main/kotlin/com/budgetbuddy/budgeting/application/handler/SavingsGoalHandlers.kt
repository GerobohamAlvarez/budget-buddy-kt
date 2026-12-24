package com.budgetbuddy.budgeting.application.handler

import java.time.Clock
import java.time.LocalDate

import com.budgetbuddy.budgeting.application.command.ChangeSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.CreateSavingsGoalCommand
import com.budgetbuddy.budgeting.application.command.DeleteSavingsGoalCommand
import com.budgetbuddy.budgeting.application.port.GoalCompletion
import com.budgetbuddy.budgeting.application.port.SavingsGoalRecord
import com.budgetbuddy.budgeting.application.port.SavingsGoalView
import com.budgetbuddy.budgeting.application.query.GoalStatus
import com.budgetbuddy.budgeting.application.query.ListSavingsGoalsQuery
import com.budgetbuddy.budgeting.application.query.SavingsGoalProgress
import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoal
import com.budgetbuddy.budgeting.domain.aggregate.SavingsGoalError
import com.budgetbuddy.budgeting.domain.policy.SavingsPlan
import com.budgetbuddy.budgeting.domain.policy.SavingsStatus
import com.budgetbuddy.budgeting.domain.repository.SavingsGoalRepository
import com.budgetbuddy.budgeting.events.SavingsGoalChanged
import com.budgetbuddy.budgeting.events.SavingsGoalCompleted
import com.budgetbuddy.budgeting.events.SavingsGoalCreated
import com.budgetbuddy.budgeting.events.SavingsGoalDeleted
import com.budgetbuddy.budgeting.events.SavingsGoalEvent
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.budgeting.events.SavingsGoalReopened
import com.budgetbuddy.ledger.events.AccountId
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map

class CreateSavingsGoalHandler(
    private val goals: SavingsGoalRepository,
    private val clock: Clock,
) : CommandHandler<CreateSavingsGoalCommand, SavingsGoalError> {
    override val commandType = CreateSavingsGoalCommand::class

    override suspend fun handle(command: CreateSavingsGoalCommand): Outcome<SavingsGoalError, Unit> {
        if (goals.load(command.savingsGoalId) != null) return Outcome.Failure(SavingsGoalError.AlreadyExists)
        return SavingsGoal
            .create(command.savingsGoalId, command.userId, command.details, LocalDate.now(clock))
            .map { goals.save(it) }
    }
}

class ChangeSavingsGoalHandler(
    private val goals: SavingsGoalRepository,
    private val clock: Clock,
) : CommandHandler<ChangeSavingsGoalCommand, SavingsGoalError> {
    override val commandType = ChangeSavingsGoalCommand::class

    override suspend fun handle(command: ChangeSavingsGoalCommand): Outcome<SavingsGoalError, Unit> {
        val goal =
            goals.loadOwned(command.savingsGoalId, command.userId)
                ?: return Outcome.Failure(SavingsGoalError.NotFound)
        return goal.change(command.details, LocalDate.now(clock)).map { goals.save(goal) }
    }
}

class DeleteSavingsGoalHandler(
    private val goals: SavingsGoalRepository,
) : CommandHandler<DeleteSavingsGoalCommand, SavingsGoalError> {
    override val commandType = DeleteSavingsGoalCommand::class

    override suspend fun handle(command: DeleteSavingsGoalCommand): Outcome<SavingsGoalError, Unit> {
        val goal =
            goals.loadOwned(command.savingsGoalId, command.userId)
                ?: return Outcome.Failure(SavingsGoalError.NotFound)
        return goal.delete().map { goals.save(goal) }
    }
}

/** Null if there is none, or it belongs to another user. */
internal suspend fun SavingsGoalRepository.loadOwned(
    id: SavingsGoalId,
    userId: UserId,
): SavingsGoal? = load(id)?.takeIf { it.userId == userId }

class ListSavingsGoalsHandler(
    private val view: SavingsGoalView,
    private val clock: Clock,
) : QueryHandler<ListSavingsGoalsQuery, List<SavingsGoalProgress>> {
    override val queryType = ListSavingsGoalsQuery::class

    override suspend fun handle(query: ListSavingsGoalsQuery): List<SavingsGoalProgress> {
        val today = LocalDate.now(clock)
        return view.goals(query.userId).map { it.progress(query.balances, today) }
    }
}

private fun SavingsGoalRecord.progress(
    balances: Map<AccountId, Long>,
    today: LocalDate,
): SavingsGoalProgress {
    val saved =
        completion?.saved?.amountMinor
            ?: details.accountId?.let(balances::get)
            ?: details.saved.amountMinor
    val plan = SavingsPlan(details.target.amountMinor, saved, details.dueOn, today, completion != null)
    return SavingsGoalProgress(this, plan.savedMinor, plan.percentage, plan.monthlyMinor, plan.status.toResult())
}

private fun SavingsStatus.toResult(): GoalStatus =
    when (this) {
        SavingsStatus.IN_PROGRESS -> GoalStatus.IN_PROGRESS
        SavingsStatus.REACHED -> GoalStatus.REACHED
        SavingsStatus.OVERDUE -> GoalStatus.OVERDUE
        SavingsStatus.COMPLETED -> GoalStatus.COMPLETED
    }

class SavingsGoalProjectionHandler(
    private val view: SavingsGoalView,
) : Projection<SavingsGoalEvent> {
    override val name = "budgeting.goals"
    override val eventType = SavingsGoalEvent::class

    override suspend fun reset() = view.clear()

    override suspend fun handle(event: SavingsGoalEvent) {
        val id = event.savingsGoalId
        when (event) {
            is SavingsGoalCreated -> view.save(event.userId, SavingsGoalRecord(id, event.details))
            is SavingsGoalChanged -> view.save(event.userId, SavingsGoalRecord(id, event.details))
            is SavingsGoalCompleted -> view.complete(id, GoalCompletion(event.completedOn, event.saved))
            is SavingsGoalReopened -> view.complete(id, null)
            is SavingsGoalDeleted -> view.remove(id)
        }
    }
}
