package com.budgetbuddy.budgeting.domain.aggregate

/** Business errors of [SavingsGoal]. */
sealed interface SavingsGoalError {
    data object NotFound : SavingsGoalError

    data object AlreadyExists : SavingsGoalError

    data object InvalidName : SavingsGoalError

    /** The target is not positive, or what is saved is negative. */
    data object InvalidAmount : SavingsGoalError

    /** A completed goal does not change until it is reopened. */
    data object AlreadyCompleted : SavingsGoalError

    data object NotCompleted : SavingsGoalError

    /** The day has already passed. */
    data object PastDate : SavingsGoalError
}
