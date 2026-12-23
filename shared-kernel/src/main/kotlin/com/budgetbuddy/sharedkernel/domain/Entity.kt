package com.budgetbuddy.sharedkernel.domain

/**
 * An object with its own identity inside an aggregate. Two entities are equal when they have
 * the same type and the same [id], whatever the rest of their state.
 *
 * Entities live inside an aggregate and change only through it: the aggregate's business methods
 * record events and its `apply` updates the entities.
 */
abstract class Entity<ID : Identity> {
    abstract val id: ID

    final override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || other.javaClass != javaClass) return false
        return (other as Entity<*>).id == id
    }

    final override fun hashCode(): Int = id.hashCode()
}
