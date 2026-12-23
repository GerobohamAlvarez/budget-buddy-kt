package com.budgetbuddy.sharedkernel.application

import com.budgetbuddy.sharedkernel.domain.DomainEvent

/**
 * Delivers stored events to the subscribed handlers. The event store publishes to it after each
 * successful append; how (synchronously, with an outbox table or through a broker) is your choice.
 */
interface EventBus {
    fun subscribe(handler: EventHandler<*>)

    suspend fun publish(events: List<DomainEvent>)
}
