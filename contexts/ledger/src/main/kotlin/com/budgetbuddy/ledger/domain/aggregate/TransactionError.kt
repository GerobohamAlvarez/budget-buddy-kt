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

    /** An expense cannot have a category of incomes, nor the other way round. */
    data object WrongKind : TransactionError

    /** A purchase is divided in two parts or more. */
    data object InvalidSplit : TransactionError

    data object InvalidAmount : TransactionError

    /** Longer than 200 characters. */
    data object InvalidDescription : TransactionError
}
