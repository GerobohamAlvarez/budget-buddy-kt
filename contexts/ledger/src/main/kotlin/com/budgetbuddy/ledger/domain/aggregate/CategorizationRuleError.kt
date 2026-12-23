package com.budgetbuddy.ledger.domain.aggregate

/** Business errors of [CategorizationRule]. A rule of another user is [NotFound]. */
sealed interface CategorizationRuleError {
    data object NotFound : CategorizationRuleError

    data object AlreadyExists : CategorizationRuleError

    /** The text needs 2 to 80 characters. */
    data object InvalidText : CategorizationRuleError

    /** The user has another rule with this text, whatever its case. */
    data object DuplicatedText : CategorizationRuleError

    data object CategoryNotFound : CategorizationRuleError
}
