package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [Account]. An account of another user is [NotFound]. */
sealed interface AccountError {
    data object NotFound : AccountError

    data object AlreadyExists : AccountError

    data object InvalidName : AccountError

    /** Beyond [com.budgetbuddy.ledger.domain.policy.Amounts.MAX_MINOR]. */
    data object InvalidOpeningBalance : AccountError
}
