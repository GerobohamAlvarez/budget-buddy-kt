package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [Account]. An account of another user is [NotFound]. */
sealed interface AccountError {
    data object NotFound : AccountError

    data object AlreadyExists : AccountError

    data object InvalidName : AccountError

    /** Beyond [com.budgetbuddy.ledger.domain.policy.Amounts.MAX_MINOR]. */
    data object InvalidOpeningBalance : AccountError

    /** Its opening balance does not change: its balance is zero. */
    data object Archived : AccountError

    /** Only an account with a zero balance can be archived, so the net worth does not jump. */
    data object BalanceNotZero : AccountError

    /** It has pending transactions or active recurring ones, so it cannot be archived. */
    data object InUse : AccountError
}
