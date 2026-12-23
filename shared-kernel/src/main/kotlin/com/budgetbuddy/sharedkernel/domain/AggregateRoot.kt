package com.budgetbuddy.sharedkernel.domain

/**
 * Root of an event-sourced aggregate: the consistency boundary that business rules protect.
 *
 * State changes only by recording events:
 *
 * 1. A business method checks the rules and, if they hold, calls [record] with a new event.
 * 2. [record] calls [apply], which changes the state, and keeps the event as uncommitted.
 * 3. The repository saves the aggregate. It reads [version] first, as the version the stream must
 *    have, and only then takes the events with [pullEvents], because [pullEvents] increments [version].
 *    Then it appends the events to the event store with that expected version.
 *
 * To rebuild a stored aggregate, [loadFromHistory] applies its past events without recording them.
 * It only works on a new, empty instance.
 *
 * If saving fails, discard this instance and load the aggregate again.
 *
 * @param ID the identifier type.
 * @param E the `sealed interface` that groups the aggregate's events.
 */
abstract class AggregateRoot<ID : Identity, E : DomainEvent> {
    abstract val id: ID

    /**
     * Number of events already persisted. Read it before calling [pullEvents]: that value is the
     * version the event store must have when saving, and [pullEvents] increments it.
     */
    var version: Long = 0
        private set
    private val uncommitted = mutableListOf<E>()

    /** Changes the state for [event]. The only place where the state changes. */
    protected abstract fun apply(event: E)

    /** Applies [event] and keeps it to be saved. */
    protected fun record(event: E) {
        apply(event)
        uncommitted += event
    }

    /** Rebuilds the state from stored events. Records nothing. Only valid on a new, empty instance. */
    fun loadFromHistory(history: List<E>) {
        check(version == 0L && uncommitted.isEmpty()) {
            "loadFromHistory only works on a new aggregate instance; " +
                "this one already has version $version and ${uncommitted.size} uncommitted events"
        }
        history.forEach { event ->
            apply(event)
            version++
        }
    }

    /**
     * Returns and clears the uncommitted events, and adds them to [version]. The repository reads
     * [version] before calling this, and persists the returned events right after.
     */
    fun pullEvents(): List<E> {
        val events = uncommitted.toList()
        uncommitted.clear()
        version += events.size
        return events
    }
}
