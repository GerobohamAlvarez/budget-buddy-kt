package com.budgetbuddy.sharedkernel.testing

import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Outcome

/**
 * Base class for command handler tests, with an in-memory event store and buses and a fixed clock.
 *
 * ```
 * class PlaceOrderHandlerTest : CommandHandlerTest() {
 *     private val handler = PlaceOrderHandler(EventSourcedOrderRepository(eventStore))
 *
 *     @Test
 *     fun `stores and publishes OrderPlaced`() = test {
 *         givenStored("order-${orderId.value}", OrderCreated(orderId))
 *         assertSuccess(handler.handle(PlaceOrderCommand(orderId, listOf(item))))
 *         assertPublished(OrderPlaced(orderId, listOf(item)))
 *     }
 * }
 * ```
 */
abstract class CommandHandlerTest {
    private val infrastructure = TestInfrastructure()

    protected val eventBus: RecordingEventBus get() = infrastructure.eventBus
    protected val eventStore: InMemoryEventStore get() = infrastructure.eventStore
    protected val commandBus: InMemoryCommandBus get() = infrastructure.commandBus
    protected val queryBus: InMemoryQueryBus get() = infrastructure.queryBus
    protected val clock: FixedClock get() = infrastructure.clock

    /** Runs a test body that can call suspend functions. */
    protected fun test(body: suspend TestScope.() -> Unit): TestResult = runTest { body() }

    /** Stores [events] in the stream [streamId] without publishing them. */
    protected fun givenStored(
        streamId: String,
        vararg events: DomainEvent,
    ) {
        eventStore.store(streamId, events.toList())
    }

    protected fun assertSuccess(outcome: Outcome<*, *>) {
        assertIs<Outcome.Success<*>>(outcome, "Expected success but was $outcome")
    }

    protected fun assertFailure(
        expected: Any?,
        outcome: Outcome<*, *>,
    ) {
        assertEquals(Outcome.Failure(expected), outcome)
    }

    /** [expected] were published in this order (other events may come in between). */
    protected fun assertPublished(vararg expected: DomainEvent) {
        eventBus.assertPublished(*expected)
    }

    /** Exactly [expected] were published, in this order and with nothing else. */
    protected fun assertPublishedExactly(vararg expected: DomainEvent) {
        eventBus.assertPublishedExactly(*expected)
    }

    protected fun assertNothingPublished() {
        eventBus.assertNothingPublished()
    }
}
