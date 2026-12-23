package com.budgetbuddy.platform.eventstore

import java.time.Clock
import java.time.ZoneOffset

import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.application.EventBus
import com.budgetbuddy.sharedkernel.domain.DomainEvent
import com.budgetbuddy.sharedkernel.infrastructure.ConcurrencyConflict
import com.budgetbuddy.sharedkernel.infrastructure.EventStore

/**
 * [EventStore] in the `events` table. It publishes inside the transaction that saves the events, so the
 * read models change with them.
 */
class JdbcEventStore(
    private val database: Database,
    private val serializer: EventSerializer,
    private val eventBus: EventBus,
    private val clock: Clock,
) : EventStore {
    override suspend fun load(streamId: String): List<DomainEvent> =
        database.query("SELECT type, data FROM events WHERE stream_id = ? ORDER BY version", streamId) { row ->
            serializer.decode(StoredEvent(row.getString(1), row.getString(2)))
        }

    override suspend fun append(
        streamId: String,
        expectedVersion: Long,
        events: List<DomainEvent>,
    ) {
        database.transaction {
            // One writer per stream at a time, until the transaction ends.
            database.query("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))", streamId) {}
            val actualVersion =
                database
                    .query("SELECT count(*) FROM events WHERE stream_id = ?", streamId) { it.getLong(1) }
                    .single()
            if (actualVersion != expectedVersion) {
                throw ConcurrencyConflict(streamId, expectedVersion, actualVersion)
            }
            val now = clock.instant().atOffset(ZoneOffset.UTC)
            events.forEachIndexed { index, event ->
                val stored = serializer.encode(event)
                database.execute(
                    "INSERT INTO events (stream_id, version, type, data, occurred_on) VALUES (?, ?, ?, ?::jsonb, ?)",
                    streamId,
                    expectedVersion + index + 1,
                    stored.type,
                    stored.data,
                    now,
                )
            }
            eventBus.publish(events)
        }
    }

    /** Every stored event in the order they happened. */
    suspend fun loadAll(): List<DomainEvent> =
        database.query("SELECT type, data FROM events ORDER BY position") { row ->
            serializer.decode(StoredEvent(row.getString(1), row.getString(2)))
        }
}
