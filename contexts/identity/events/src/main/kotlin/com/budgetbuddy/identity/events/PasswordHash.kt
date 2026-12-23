package com.budgetbuddy.identity.events

import kotlinx.serialization.Serializable

import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Hash of a password. */
@Serializable
@JvmInline
value class PasswordHash(
    val value: String,
) : ValueObject {
    init {
        require(value.isNotBlank()) { "Password hash cannot be blank" }
    }
}
