package com.budgetbuddy.budgeting.domain.aggregate

import java.time.LocalDate

import com.budgetbuddy.budgeting.events.SavingsGoalChanged
import com.budgetbuddy.budgeting.events.SavingsGoalCompleted
import com.budgetbuddy.budgeting.events.SavingsGoalCreated
import com.budgetbuddy.budgeting.events.SavingsGoalDeleted
import com.budgetbuddy.budgeting.events.SavingsGoalDetails
import com.budgetbuddy.budgeting.events.SavingsGoalEvent
import com.budgetbuddy.budgeting.events.SavingsGoalId
import com.budgetbuddy.budgeting.events.SavingsGoalReopened
import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.Outcome
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.domain.map
// kordon:imports

/** An amount that a user wants to have saved by a day. */
class SavingsGoal private constructor() : AggregateRoot<SavingsGoalId, SavingsGoalEvent>() {
    override lateinit var id: SavingsGoalId
        private set
    lateinit var userId: UserId
        private set
    private lateinit var details: SavingsGoalDetails
    private var completed = false
    var deleted = false
        private set

    companion object {
        const val MAX_NAME_LENGTH = 50
        const val MAX_MINOR = 100_000_000_000_00L

        fun create(
            id: SavingsGoalId,
            userId: UserId,
            details: SavingsGoalDetails,
            today: LocalDate,
        ): Outcome<SavingsGoalError, SavingsGoal> {
            if (details.dueOn < today) return Outcome.Failure(SavingsGoalError.PastDate)
            return valid(details).map { SavingsGoal().apply { record(SavingsGoalCreated(id, userId, it)) } }
        }

        fun rebuild(history: List<SavingsGoalEvent>): SavingsGoal {
            val savingsGoal = SavingsGoal()
            savingsGoal.loadFromHistory(history)
            return savingsGoal
        }

        private fun valid(details: SavingsGoalDetails): Outcome<SavingsGoalError, SavingsGoalDetails> {
            val name = details.name.trim()
            return when {
                name.length !in 1..MAX_NAME_LENGTH -> Outcome.Failure(SavingsGoalError.InvalidName)
                !details.target.isBetween(1) || !details.saved.isBetween(0) -> INVALID_AMOUNT
                else -> Outcome.Success(details.copy(name = name))
            }
        }

        private val INVALID_AMOUNT = Outcome.Failure(SavingsGoalError.InvalidAmount)

        private fun Money.isBetween(least: Long) = amountMinor in least..MAX_MINOR
    }

    /** A goal whose day has passed can still change, but not to another past day. */
    fun change(
        newDetails: SavingsGoalDetails,
        today: LocalDate,
    ): Outcome<SavingsGoalError, Unit> {
        if (deleted) return Outcome.Failure(SavingsGoalError.NotFound)
        if (completed) return Outcome.Failure(SavingsGoalError.AlreadyCompleted)
        if (newDetails.dueOn < today && newDetails.dueOn != details.dueOn) {
            return Outcome.Failure(SavingsGoalError.PastDate)
        }
        return valid(newDetails).map { if (it != details) record(SavingsGoalChanged(id, userId, it)) }
    }

    /** Closes the goal, reached or not, with what is [saved] today. */
    fun complete(
        saved: Money,
        today: LocalDate,
    ): Outcome<SavingsGoalError, Unit> {
        if (deleted) return Outcome.Failure(SavingsGoalError.NotFound)
        if (completed) return Outcome.Failure(SavingsGoalError.AlreadyCompleted)
        record(SavingsGoalCompleted(id, userId, today, saved))
        return Outcome.Success(Unit)
    }

    fun reopen(): Outcome<SavingsGoalError, Unit> {
        if (deleted) return Outcome.Failure(SavingsGoalError.NotFound)
        if (!completed) return Outcome.Failure(SavingsGoalError.NotCompleted)
        record(SavingsGoalReopened(id, userId))
        return Outcome.Success(Unit)
    }

    fun delete(): Outcome<SavingsGoalError, Unit> {
        if (deleted) return Outcome.Failure(SavingsGoalError.NotFound)
        record(SavingsGoalDeleted(id, userId))
        return Outcome.Success(Unit)
    }

    override fun apply(event: SavingsGoalEvent) {
        when (event) {
            is SavingsGoalCreated -> {
                id = event.savingsGoalId
                userId = event.userId
                details = event.details
            }

            is SavingsGoalChanged -> {
                details = event.details
            }

            is SavingsGoalDeleted -> {
                deleted = true
            }

            is SavingsGoalCompleted -> {
                completed = true
            }

            is SavingsGoalReopened -> {
                completed = false
            }
            // kordon:apply
        }
    }
}
