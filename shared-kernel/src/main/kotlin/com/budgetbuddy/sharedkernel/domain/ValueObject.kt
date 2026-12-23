package com.budgetbuddy.sharedkernel.domain

/**
 * Marker for value objects: immutable values compared by their content, not by identity.
 *
 * Implement it with a `data class` whose properties are all `val`, and check its invariants in `init`:
 *
 * ```
 * data class Price(val amount: Long) : ValueObject {
 *     init { require(amount >= 0) { "Price cannot be negative" } }
 * }
 * ```
 */
interface ValueObject
