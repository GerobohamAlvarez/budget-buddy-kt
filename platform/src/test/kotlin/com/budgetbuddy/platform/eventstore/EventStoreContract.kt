package com.budgetbuddy.platform.eventstore

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext

import org.junit.jupiter.api.Test

import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.infrastructure.ConcurrencyConflict
import com.budgetbuddy.sharedkernel.infrastructure.EventStore
import com.budgetbuddy.sharedkernel.testing.RecordingEventBus

/** What every [EventStore] of the platform must do; each implementation runs these tests. */
abstract class EventStoreContract {
    protected val eventBus = RecordingEventBus()

    protected abstract val store: EventStore

    /** An event the store under test can save, different for each [number]. */
    protected abstract fun event(number: Int): DomainEvent

    @Test
    fun `unknown stream is empty`() = runTest { assertEquals(emptyList(), store.load("test-unknown")) }

    @Test
    fun `appends in order and publishes`() =
        runTest {
            store.append("test-1", 0, listOf(event(1), event(2)))
            store.append("test-1", 2, listOf(event(3)))
            store.append("test-2", 0, listOf(event(4)))
            assertEquals(listOf(event(1), event(2), event(3)), store.load("test-1"))
            assertEquals(listOf(event(4)), store.load("test-2"))
            eventBus.assertPublishedExactly(event(1), event(2), event(3), event(4))
        }

    @Test
    fun `rejects another version and saves nothing`() =
        runTest {
            store.append("test-1", 0, listOf(event(1)))
            assertFailsWith<ConcurrencyConflict> { store.append("test-1", 0, listOf(event(2))) }
            assertFailsWith<ConcurrencyConflict> { store.append("test-1", 5, listOf(event(2))) }
            assertEquals(listOf(event(1)), store.load("test-1"))
            eventBus.assertPublishedExactly(event(1))
        }

    @Test
    fun `only one of several concurrent appends wins`() =
        runTest {
            val wins =
                withContext(Dispatchers.Default) {
                    (1..20)
                        .map { number ->
                            async {
                                try {
                                    store.append("test-1", 0, listOf(event(number)))
                                    1
                                } catch (_: ConcurrencyConflict) {
                                    0
                                }
                            }
                        }.awaitAll()
                        .sum()
                }
            assertEquals(1, wins)
            assertEquals(1, store.load("test-1").size)
        }
}
