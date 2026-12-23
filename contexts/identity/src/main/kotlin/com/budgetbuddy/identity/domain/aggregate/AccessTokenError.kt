package com.budgetbuddy.identity.domain.aggregate

/** Business errors of [AccessToken]. A token of another user is [NotFound]. */
sealed interface AccessTokenError {
    data object NotFound : AccessTokenError

    data object AlreadyExists : AccessTokenError

    data object InvalidName : AccessTokenError
}
