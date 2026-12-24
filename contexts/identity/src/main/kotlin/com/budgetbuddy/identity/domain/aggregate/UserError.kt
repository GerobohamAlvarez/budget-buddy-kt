package com.budgetbuddy.identity.domain.aggregate

/** Business errors of [User]. Shared by the aggregate's business methods and by every command on it. */
sealed interface UserError {
    data object NotFound : UserError

    data object AlreadyExists : UserError

    data object EmailAlreadyRegistered : UserError

    data object InvalidEmail : UserError

    /** Fewer than 10 characters, or the same as the email. */
    data object WeakPassword : UserError

    /** The current password, asked before changing it, is not this one. */
    data object WrongPassword : UserError

    data object InvalidName : UserError

    /** Something the user says about their life is out of range, or the note is too long. */
    data object InvalidAbout : UserError

    /** The base currency cannot change once the user has transactions. */
    data object BaseCurrencyLocked : UserError
}
