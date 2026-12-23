package com.budgetbuddy.platform.eventstore

import com.budgetbuddy.sharedkernel.domain.DomainEvent

class InMemoryEventStoreTest : EventStoreContract() {
    private data class Numbered(
        val number: Int,
    ) : DomainEvent

    override val store = InMemoryEventStore(eventBus)

    override fun event(number: Int): DomainEvent = Numbered(number)
}
