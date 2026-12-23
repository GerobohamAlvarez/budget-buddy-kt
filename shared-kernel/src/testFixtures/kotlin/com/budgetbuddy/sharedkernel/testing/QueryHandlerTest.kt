package com.budgetbuddy.sharedkernel.testing

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

import com.budgetbuddy.sharedkernel.domain.DomainEvent

/**
 * Base class for query handler tests, with an in-memory event store and buses and a fixed clock.
 *
 * ```
 * class GetOrderByIdHandlerTest : QueryHandlerTest() {
 *     private val handler = GetOrderByIdHandler(EventSourcedOrderRepository(eventStore))
 *
 *     @Test
 *     fun `returns the order`() = test {
 *         givenStored("order-${orderId.value}", OrderCreated(orderId))
 *         assertEquals(GetOrderByIdResult(orderId), handler.handle(GetOrderByIdQuery(orderId)))
 *     }
 * }
 * ```
 */
abstract class QueryHandlerTest {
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
}
