package com.budgetbuddy.sharedkernel.domain

/**
 * A business rule that a candidate satisfies or not. Specifications combine with [and], [or] and `!`:
 *
 * ```
 * val canShip = isPaid and !isCancelled
 * if (canShip.isSatisfiedBy(order)) { ... }
 * ```
 */
fun interface Specification<T> {
    fun isSatisfiedBy(candidate: T): Boolean

    /** Satisfied when both this and [other] are satisfied. */
    infix fun and(other: Specification<T>): Specification<T> {
        val self = this
        return Specification { candidate -> self.isSatisfiedBy(candidate) && other.isSatisfiedBy(candidate) }
    }

    /** Satisfied when this or [other] is satisfied. */
    infix fun or(other: Specification<T>): Specification<T> {
        val self = this
        return Specification { candidate -> self.isSatisfiedBy(candidate) || other.isSatisfiedBy(candidate) }
    }

    /** Satisfied when this is not satisfied. */
    operator fun not(): Specification<T> {
        val self = this
        return Specification { candidate -> !self.isSatisfiedBy(candidate) }
    }
}
