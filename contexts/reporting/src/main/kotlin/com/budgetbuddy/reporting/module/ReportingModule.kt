package com.budgetbuddy.reporting.module

import java.time.Clock

import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.infrastructure.EventStore
// kordon:imports

/**
 * Wiring of the reporting context: its repositories and handlers, built with plain constructors.
 * `kordon add` inserts new lines above each `// kordon:` marker; keep the markers.
 */
class ReportingModule(
    eventStore: EventStore,
    clock: Clock,
) : ContextModule {
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            // kordon:event-handlers
        )
}
