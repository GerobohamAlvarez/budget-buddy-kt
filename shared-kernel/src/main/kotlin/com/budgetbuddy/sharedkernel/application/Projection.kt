package com.budgetbuddy.sharedkernel.application

import com.budgetbuddy.sharedkernel.domain.DomainEvent

/**
 * An [EventHandler] that only keeps a read model, so it can be rebuilt by handling every past event again.
 * A handler with any other effect must not be a projection.
 */
interface Projection<E : DomainEvent> : EventHandler<E> {
    /** Stable name of the read model. */
    val name: String

    /** Increase it when the read model changes, to rebuild it at the next start. */
    val version: Int get() = 1

    /** Empties the read model. */
    suspend fun reset()
}
