package com.budgetbuddy.ledger.domain.policy

/** Rule for the names of accounts and categories: 1 to 80 characters, without spaces around. */
object Names {
    const val MAX_LENGTH = 80

    /** The trimmed name, or null if it is not valid. */
    fun valid(typed: String): String? = typed.trim().takeIf { it.length in 1..MAX_LENGTH }
}
