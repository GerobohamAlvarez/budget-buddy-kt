package com.budgetbuddy.sharedkernel.testing

/**
 * In-memory infrastructure for tests: the event store publishes to the recording event bus,
 * and the clock is fixed.
 */
class TestInfrastructure {
    val eventBus: RecordingEventBus = RecordingEventBus()
    val eventStore: InMemoryEventStore = InMemoryEventStore(eventBus)
    val commandBus: InMemoryCommandBus = InMemoryCommandBus()
    val queryBus: InMemoryQueryBus = InMemoryQueryBus()
    val clock: FixedClock = FixedClock()
}
