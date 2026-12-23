package com.budgetbuddy.sharedkernel.application

import kotlin.reflect.KClass

import com.budgetbuddy.sharedkernel.domain.DomainEvent

/**
 * Reacts to a stored domain event: updates a read model, calls an external system or reacts
 * to another context. An event can have zero or many handlers.
 */
interface EventHandler<E : DomainEvent> {
    /** The event this handler reacts to; the [EventBus] delivers by it. */
    val eventType: KClass<E>

    suspend fun handle(event: E)
}
