package com.budgetbuddy.sharedkernel.testing

import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.application.Command
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.Query
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Outcome

/**
 * Base class for tests of a whole bounded context: the real module, built on in-memory
 * infrastructure, with its handlers registered in in-memory buses.
 *
 * It includes the completeness test: every command and query of the context must have a handler
 * registered in the module.
 *
 * ```
 * class ExampleContextTest : ContextTest<ExampleModule>(
 *     commands = ExampleCommand::class,
 *     queries = ExampleQuery::class,
 *     module = { infra -> ExampleModule(infra.eventStore, infra.clock) },
 * ) {
 *     @Test
 *     fun `placed order is stored`() = test {
 *         dispatch(CreateOrderCommand(orderId))
 *         dispatch(PlaceOrderCommand(orderId, listOf(item)))
 *         assertPublished(OrderPlaced(orderId, listOf(item)))
 *     }
 * }
 * ```
 *
 * @param commands the sealed interface of the context's commands.
 * @param queries the sealed interface of the context's queries.
 * @param module builds the context module on the test infrastructure.
 */
abstract class ContextTest<M : ContextModule>(
    private val commands: KClass<out Command<*>>,
    private val queries: KClass<out Query<*>>,
    module: (TestInfrastructure) -> M,
) {
    protected val infra: TestInfrastructure = TestInfrastructure()
    protected val module: M = module(infra)

    init {
        this.module.commandHandlers.forEach(infra.commandBus::register)
        this.module.queryHandlers.forEach(infra.queryBus::register)
        this.module.eventHandlers.forEach(infra.eventBus::subscribe)
    }

    /** Runs a test body that can call suspend functions. */
    protected fun test(body: suspend TestScope.() -> Unit): TestResult = runTest { body() }

    protected suspend fun <E> dispatch(command: Command<E>): Outcome<E, Unit> = infra.commandBus.dispatch(command)

    protected suspend fun <R> ask(query: Query<R>): R = infra.queryBus.ask(query)

    /** Stores [events] in the stream [streamId] without publishing them. */
    protected fun givenStored(
        streamId: String,
        vararg events: DomainEvent,
    ) {
        infra.eventStore.store(streamId, events.toList())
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
        infra.eventBus.assertPublished(*expected)
    }

    /** Exactly [expected] were published, in this order and with nothing else. */
    protected fun assertPublishedExactly(vararg expected: DomainEvent) {
        infra.eventBus.assertPublishedExactly(*expected)
    }

    protected fun assertNothingPublished() {
        infra.eventBus.assertNothingPublished()
    }

    @Test
    fun `every command and query has a handler in the module`() {
        assertTrue(commands.isSealed, "${commands.simpleName} must be a sealed interface")
        assertTrue(queries.isSealed, "${queries.simpleName} must be a sealed interface")
        val missing =
            leaves(commands).filterNot(infra.commandBus::handles) +
                leaves(queries).filterNot(infra.queryBus::handles)
        assertTrue(
            missing.isEmpty(),
            "No handler registered in ${module::class.simpleName} for: ${missing.joinToString {
                it.simpleName.toString()
            }}",
        )
    }

    /** The concrete commands or queries of a sealed hierarchy, following nested sealed types. */
    private fun leaves(type: KClass<*>): List<KClass<*>> =
        if (type.isSealed) type.sealedSubclasses.flatMap { leaves(it) } else listOf(type)
}
