package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [Recurrence]. A recurrence of another user is [NotFound]. */
sealed interface RecurrenceError {
    data object NotFound : RecurrenceError

    data object AlreadyExists : RecurrenceError

    data object AccountNotFound : RecurrenceError

    data object AccountArchived : RecurrenceError

    data object CategoryNotFound : RecurrenceError

    data object InvalidAmount : RecurrenceError

    /** A recurrence needs a description, of up to 200 characters. */
    data object InvalidDescription : RecurrenceError

    /** It ends before it starts. */
    data object InvalidPeriod : RecurrenceError

    data object Stopped : RecurrenceError
}
