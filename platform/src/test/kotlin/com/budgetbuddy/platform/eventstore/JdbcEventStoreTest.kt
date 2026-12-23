package com.budgetbuddy.platform.eventstore

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Contextual
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test

import com.budgetbuddy.platform.projection.ProjectionRebuilder
import com.budgetbuddy.platform.testing.TestDatabase
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.domain.Currency
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.domain.Money
import com.budgetbuddy.sharedkernel.domain.UserId
import com.budgetbuddy.sharedkernel.testing.FixedClock

@Serializable
private sealed interface SampleEvent : DomainEvent

@Serializable
@SerialName("test.Counted.v1")
private data class Counted(
    @Contextual val userId: UserId,
    @Contextual val amount: Money,
    @Contextual val date: LocalDate,
    val note: String? = null,
) : SampleEvent

class JdbcEventStoreTest : EventStoreContract() {
    private val database = TestDatabase.create()
    private val serializer = EventSerializer(listOf(EventFamily(SampleEvent::class, SampleEvent.serializer())))

    override val store = JdbcEventStore(database, serializer, eventBus, FixedClock())

    override fun event(number: Int): DomainEvent =
        Counted(UserId("ana"), Money(number.toLong(), Currency.EUR), LocalDate.of(2026, 1, 1))

    private class Total(
        override val version: Int = 1,
    ) : Projection<SampleEvent> {
        var total = 0L
        override val name = "total"
        override val eventType = SampleEvent::class

        override suspend fun reset() {
            total = 0
        }

        override suspend fun handle(event: SampleEvent) {
            total += (event as Counted).amount.amountMinor
        }
    }

    @AfterEach
    fun close() = database.close()

    @Test
    fun `stores stable names and readable data`() {
        val stored = serializer.encode(event(5))
        assertEquals("test.Counted.v1", stored.type)
        assertEquals(
            """{"userId":"ana","amount":{"amountMinor":5,"currency":"EUR"},"date":"2026-01-01","note":null}""",
            stored.data,
        )
    }

    @Test
    fun `a failure after saving undoes everything`() =
        runTest {
            assertFailsWith<IllegalStateException> {
                database.transaction {
                    store.append("test-1", 0, listOf(event(1)))
                    error("stop")
                }
            }
            assertEquals(emptyList(), store.load("test-1"))
        }

    @Test
    fun `rebuilds a read model when it is new or its version changes`() =
        runTest {
            store.append("test-1", 0, listOf(event(1), event(2)))
            val rebuilder = ProjectionRebuilder(database, store)
            val first = Total()
            assertEquals(listOf("total"), rebuilder.rebuild(listOf(first)))
            assertEquals(3, first.total)
            assertEquals(emptyList(), rebuilder.rebuild(listOf(Total())))
            assertEquals(listOf("total"), rebuilder.rebuild(listOf(Total(version = 2))))
        }
}
