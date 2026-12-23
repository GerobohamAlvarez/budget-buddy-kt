package com.budgetbuddy.sharedkernel.domain

/**
 * Identifier of an aggregate or entity. It is an immutable value object compared by type and value:
 * two identifiers of different types are never equal, even if they share the same value.
 *
 * Each identifier only extends this class and generates a UUID when no value is given:
 *
 * ```
 * class OrderId(value: String = Identity.generate()) : Identity(value)
 *
 * OrderId()          // a new identifier
 * OrderId(stored)    // rebuilt from a stored value
 * ```
 */
abstract class Identity(
    val value: String,
) : ValueObject {
    init {
        require(value.isNotBlank()) { "${javaClass.simpleName} cannot be blank" }
    }

    final override fun equals(other: Any?) =
        other != null && other.javaClass == javaClass && (other as Identity).value == value

    final override fun hashCode() = 31 * javaClass.hashCode() + value.hashCode()

    final override fun toString() = value

    companion object {
        /** A new random value for an identifier. */
        fun generate(): String =
            java.util.UUID
                .randomUUID()
                .toString()
    }
}
