package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [Category]. A category of another user is [NotFound]. */
sealed interface CategoryError {
    data object NotFound : CategoryError

    data object AlreadyExists : CategoryError

    data object InvalidName : CategoryError

    data object InvalidColor : CategoryError

    /** The user has another category of the same kind with this name, whatever its case. */
    data object DuplicatedName : CategoryError

    /** It has transactions, recurring ones or rules: they need another category before deleting it. */
    data object InUse : CategoryError

    /** What it has can only move to another category of the user of the same kind. */
    data object InvalidReplacement : CategoryError
}
