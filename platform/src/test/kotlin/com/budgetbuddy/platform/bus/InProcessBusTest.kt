package com.budgetbuddy.platform.bus

import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest

import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.application.Command
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.Query
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Outcome

class InProcessBusTest {
    private data class Fail(
        val reason: String,
    ) : Command<String>

    private class FailHandler : CommandHandler<Fail, String> {
        override val commandType: KClass<Fail> = Fail::class

        override suspend fun handle(command: Fail): Outcome<String, Unit> = Outcome.Failure(command.reason)
    }

    private data class Double(
        val number: Int,
    ) : Query<Int>

    private class DoubleHandler : QueryHandler<Double, Int> {
        override val queryType: KClass<Double> = Double::class

        override suspend fun handle(query: Double): Int = query.number * 2
    }

    private sealed interface Happened : DomainEvent

    private data class First(
        val number: Int,
    ) : Happened

    private data class Second(
        val number: Int,
    ) : Happened

    private class Collector<E : DomainEvent>(
        override val eventType: KClass<E>,
    ) : EventHandler<E> {
        val received = mutableListOf<E>()

        override suspend fun handle(event: E) {
            received += event
        }
    }

    @Test
    fun `command reaches its handler and returns its outcome`() =
        runTest {
            val bus = InProcessCommandBus()
            bus.register(FailHandler())
            assertEquals(Outcome.Failure("no"), bus.dispatch(Fail("no")))
        }

    @Test
    fun `command bus rejects a second handler and an unknown command`() =
        runTest {
            val bus = InProcessCommandBus()
            assertFailsWith<IllegalStateException> { bus.dispatch(Fail("no")) }
            bus.register(FailHandler())
            assertFailsWith<IllegalArgumentException> { bus.register(FailHandler()) }
        }

    @Test
    fun `query reaches its handler`() =
        runTest {
            val bus = InProcessQueryBus()
            assertFailsWith<IllegalStateException> { bus.ask(Double(2)) }
            bus.register(DoubleHandler())
            assertEquals(4, bus.ask(Double(2)))
            assertFailsWith<IllegalArgumentException> { bus.register(DoubleHandler()) }
        }

    @Test
    fun `events are delivered in order to the handlers of their type`() =
        runTest {
            val bus = InProcessEventBus()
            val first = Collector(First::class)
            val all = Collector(Happened::class)
            bus.subscribe(first)
            bus.subscribe(all)
            bus.publish(listOf(First(1), Second(2), First(3)))
            assertEquals(listOf(First(1), First(3)), first.received)
            assertEquals(listOf(First(1), Second(2), First(3)), all.received)
        }
}
