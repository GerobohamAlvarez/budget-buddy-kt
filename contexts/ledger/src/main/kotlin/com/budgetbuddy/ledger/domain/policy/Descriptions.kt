package com.budgetbuddy.ledger.domain.policy

/** Rule for descriptions: up to 200 characters, without spaces around. They may be empty. */
object Descriptions {
    const val MAX_LENGTH = 200

    /** The trimmed description, or null if it is too long. */
    fun valid(typed: String): String? = typed.trim().takeIf { it.length <= MAX_LENGTH }
}
