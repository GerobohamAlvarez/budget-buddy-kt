package com.budgetbuddy.sharedkernel.domain

/**
 * Marker for domain events: immutable facts that already happened, named in the past tense
 * (`OrderPlaced`). Aggregates record them and the event store persists them in order.
 *
 * Each aggregate groups its events in a `sealed interface` that extends this one, so `apply`
 * can handle them with an exhaustive `when`.
 */
interface DomainEvent
