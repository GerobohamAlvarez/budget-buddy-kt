package com.budgetbuddy.platform.projection

import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.platform.eventstore.JdbcEventStore
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.domain.DomainEvent

/** Builds at start the read models that are new, or whose version changed, from the stored events. */
class ProjectionRebuilder(
    private val database: Database,
    private val eventStore: JdbcEventStore,
) {
    /** Returns the names of the rebuilt read models. */
    suspend fun rebuild(projections: List<Projection<*>>): List<String> =
        database.transaction {
            val built =
                database.query("SELECT name, version FROM projections") { it.getString(1) to it.getInt(2) }.toMap()
            val outdated = projections.filter { built[it.name] != it.version }
            if (outdated.isNotEmpty()) {
                outdated.forEach { it.reset() }
                val events = eventStore.loadAll()
                outdated.forEach { replay(events, it) }
                outdated.forEach { projection ->
                    database.execute(
                        "INSERT INTO projections (name, version) VALUES (?, ?) " +
                            "ON CONFLICT (name) DO UPDATE SET version = excluded.version",
                        projection.name,
                        projection.version,
                    )
                }
            }
            outdated.map { it.name }
        }

    private suspend fun replay(
        events: List<DomainEvent>,
        projection: Projection<*>,
    ) {
        for (event in events) {
            if (projection.eventType.isInstance(event)) {
                @Suppress("UNCHECKED_CAST")
                (projection as EventHandler<DomainEvent>).handle(event)
            }
        }
    }
}
