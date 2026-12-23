package com.budgetbuddy.identity.events

import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Email of a user, already normalized: trimmed and in lower case. */
@Serializable
@JvmInline
value class Email(
    val value: String,
) : ValueObject {
    init {
        require('@' in value && value == value.trim().lowercase()) { "Not a normalized email" }
    }
}
