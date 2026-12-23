package com.budgetbuddy.platform.bus

import java.util.concurrent.CopyOnWriteArrayList

import com.budgetbuddy.sharedkernel.application.EventBus
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.domain.DomainEvent

/**
 * [EventBus] that delivers each event synchronously, in order, to every subscribed handler of its type.
 * When [publish] returns, the read models are up to date.
 */
class InProcessEventBus : EventBus {
    private val handlers = CopyOnWriteArrayList<EventHandler<*>>()

    override fun subscribe(handler: EventHandler<*>) {
        handlers += handler
    }

    override suspend fun publish(events: List<DomainEvent>) {
        for (event in events) {
            for (handler in handlers) {
                if (handler.eventType.isInstance(event)) {
                    @Suppress("UNCHECKED_CAST")
                    (handler as EventHandler<DomainEvent>).handle(event)
                }
            }
        }
    }
}
