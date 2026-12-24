package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [Transaction]. A transaction of another user is [NotFound]. */
sealed interface TransactionError {
    data object NotFound : TransactionError

    data object AlreadyExists : TransactionError

    data object AccountNotFound : TransactionError

    data object CategoryNotFound : TransactionError

    /** The transactions of an archived account do not change. */
    data object AccountArchived : TransactionError

    /** Only a pending occurrence of a recurrence can be skipped, and only what was one can go back to it. */
    data object NotPending : TransactionError

    /** A transfer is never pending, so a pending transaction cannot become one until it is confirmed. */
    data object StillPending : TransactionError

    /** An expense cannot have a category of incomes, nor the other way round. */
    data object WrongKind : TransactionError

    /** A purchase is divided in two parts or more. */
    data object InvalidSplit : TransactionError

    /** Some line of the statement was imported meanwhile. */
    data object AlreadyImported : TransactionError

    /** A line of a statement cannot be a transfer from an account to itself. */
    data object SameAccount : TransactionError

    data object InvalidAmount : TransactionError

    /** Longer than 200 characters. */
    data object InvalidDescription : TransactionError
}
