package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [Transaction]. A transaction of another user is [NotFound]. */
sealed interface TransactionError {
    data object NotFound : TransactionError

    data object AlreadyExists : TransactionError

    data object AccountNotFound : TransactionError

    data object CategoryNotFound : TransactionError

    data object InvalidAmount : TransactionError

    /** Longer than 200 characters. */
    data object InvalidDescription : TransactionError
}
