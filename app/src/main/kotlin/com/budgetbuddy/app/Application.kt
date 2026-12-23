package com.budgetbuddy.app

import java.time.Clock

import com.budgetbuddy.budgeting.module.BudgetingModule
import com.budgetbuddy.identity.module.IdentityModule
import com.budgetbuddy.ledger.module.LedgerModule
import com.budgetbuddy.reporting.module.ReportingModule
import com.budgetbuddy.sharedkernel.application.CommandBus
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.EventBus
import com.budgetbuddy.sharedkernel.application.QueryBus
import com.budgetbuddy.sharedkernel.infrastructure.EventStore
// kordon:imports

/**
 * Bootstrap of the application: creates the shared infrastructure, builds the module of every
 * bounded context and registers their handlers in the buses.
 *
 * The event store and the buses are yours to implement; until then this fails with a clear message.
 */
fun main() {
    // TODO(kordon): provide the implementations of the event bus, event store and buses
    val eventBus: EventBus = TODO("Provide an EventBus implementation")
    val eventStore: EventStore = TODO("Provide an EventStore implementation that publishes to eventBus")
    val commandBus: CommandBus = TODO("Provide a CommandBus implementation")
    val queryBus: QueryBus = TODO("Provide a QueryBus implementation")
    val clock = Clock.systemUTC()

    val modules =
        listOf<ContextModule>(
            IdentityModule(eventStore, clock),
            LedgerModule(eventStore, clock),
            BudgetingModule(eventStore, clock),
            ReportingModule(eventStore, clock),
            // kordon:modules
        )

    modules.forEach { module ->
        module.commandHandlers.forEach(commandBus::register)
        module.queryHandlers.forEach(queryBus::register)
        module.eventHandlers.forEach(eventBus::subscribe)
    }
}
