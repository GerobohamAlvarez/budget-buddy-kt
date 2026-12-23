package com.budgetbuddy.sharedkernel.testing

import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

import com.budgetbuddy.sharedkernel.domain.DomainEvent

/**
 * Base class for event handler tests, with an in-memory event store and buses and a fixed clock.
 * The handler is called directly with the event, as the event bus would.
 *
 * ```
 * class IssueInvoiceOnOrderPlacedHandlerTest : EventHandlerTest() {
 *     private val handler = IssueInvoiceOnOrderPlacedHandler(EventSourcedInvoiceRepository(eventStore))
 *
 *     @Test
 *     fun `issues the invoice`() = test {
 *         handler.handle(OrderPlaced(orderId, listOf(item)))
 *         assertPublished(InvoiceIssued(invoiceId, orderId))
 *     }
 * }
 * ```
 */
abstract class EventHandlerTest {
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
