package com.budgetbuddy.sharedkernel.testing

import kotlin.test.assertEquals
import kotlin.test.fail

import com.budgetbuddy.sharedkernel.domain.AggregateRoot
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Outcome

/**
 * Base class for aggregate tests: given past events, when an action runs, then these events
 * are recorded (or this business error is returned).
 *
 * ```
 * class OrderTest : AggregateTest<Order, OrderEvent>(Order::rebuild) {
 *     @Test
 *     fun `places an order`() =
 *         given(OrderCreated(orderId))
 *             .`when` { it.place(listOf(item)) }
 *             .thenEvents(OrderPlaced(orderId, listOf(item)))
 * }
 * ```
 *
 * @param rebuild rebuilds the aggregate from its history, usually `Aggregate::rebuild`.
 */
abstract class AggregateTest<A : AggregateRoot<*, E>, E : DomainEvent>(
    private val rebuild: (List<E>) -> A,
) {
    /** An aggregate rebuilt from [history]. */
    protected fun given(vararg history: E): Given = Given(rebuild(history.toList()))

    /** A new aggregate, created by [create] (usually `Aggregate.create(...)`). */
    protected fun creating(create: () -> A): Then {
        val aggregate = create()
        return Then(aggregate, aggregate)
    }

    protected inner class Given(
        private val aggregate: A,
    ) {
        /** Runs [action] on the aggregate; its result is checked by [Then.thenFailure]. */
        fun `when`(action: (A) -> Any?): Then = Then(aggregate, action(aggregate))
    }

    protected inner class Then(
        private val aggregate: A,
        private val result: Any?,
    ) {
        /** The action succeeded and recorded exactly [expected], in order. */
        fun thenEvents(vararg expected: E) {
            if (result is Outcome.Failure<*>) fail("Expected events but the action failed with ${result.error}")
            assertEquals(expected.toList(), aggregate.pullEvents())
        }

        /** The action returned `Outcome.Failure(expected)` and recorded nothing. */
        fun thenFailure(expected: Any?) {
            assertEquals(Outcome.Failure(expected), result)
            assertEquals(emptyList(), aggregate.pullEvents(), "A failed action must not record events")
        }

        /** The action recorded no events. */
        fun thenNoEvents() {
            assertEquals(emptyList(), aggregate.pullEvents())
        }
    }
}
