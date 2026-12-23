package com.budgetbuddy.sharedkernel.testing

import kotlin.test.fail

import com.budgetbuddy.sharedkernel.application.EventBus
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.domain.DomainEvent

/** [EventBus] for tests: delivers each event to the subscribed handlers and records everything published. */
class RecordingEventBus : EventBus {
    private val handlers = mutableListOf<EventHandler<*>>()
    private val recorded = mutableListOf<DomainEvent>()

    /** Every event published so far, in order. */
    val published: List<DomainEvent> get() = recorded.toList()

    override fun subscribe(handler: EventHandler<*>) {
        handlers += handler
    }

    override suspend fun publish(events: List<DomainEvent>) {
        for (event in events) {
            recorded += event
            for (handler in handlers) {
                if (handler.eventType.isInstance(event)) {
                    @Suppress("UNCHECKED_CAST")
                    (handler as EventHandler<DomainEvent>).handle(event)
                }
            }
        }
    }

    /** Fails unless [expected] were published in this order (other events may come in between). */
    fun assertPublished(vararg expected: DomainEvent) {
        var found = 0
        for (event in recorded) {
            if (found < expected.size && event == expected[found]) found++
        }
        if (found < expected.size) {
            fail(
                "Expected these events to be published, in this order:\n${list(
                    expected.toList(),
                )}\nbut were:\n${list(recorded)}",
            )
        }
    }

    /** Fails unless exactly [expected] were published, in this order and with nothing else. */
    fun assertPublishedExactly(vararg expected: DomainEvent) {
        if (recorded != expected.toList()) {
            fail("Expected exactly these published events:\n${list(expected.toList())}\nbut were:\n${list(recorded)}")
        }
    }

    /** Fails if any event was published. */
    fun assertNothingPublished() {
        if (recorded.isNotEmpty()) fail("Expected no published events but were:\n${list(recorded)}")
    }

    private fun list(events: List<DomainEvent>): String =
        if (events.isEmpty()) {
            "  (none)"
        } else {
            events.joinToString("\n") {
                "  $it"
            }
        }
}
