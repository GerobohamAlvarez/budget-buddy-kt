package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [Transfer]. A transfer of another user is [NotFound]. */
sealed interface TransferError {
    data object NotFound : TransferError

    data object AlreadyExists : TransferError

    data object AccountNotFound : TransferError

    data object AccountArchived : TransferError

    /** From an account to itself. */
    data object SameAccount : TransferError

    data object InvalidAmount : TransferError

    data object InvalidDescription : TransferError
}
