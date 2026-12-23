package com.budgetbuddy.app

import java.time.Clock

import com.budgetbuddy.budgeting.module.BudgetingModule
import com.budgetbuddy.identity.infrastructure.readmodel.InMemoryUserDirectory
import com.budgetbuddy.identity.module.IdentityModule
import com.budgetbuddy.ledger.module.LedgerModule
import com.budgetbuddy.platform.bus.InProcessCommandBus
import com.budgetbuddy.platform.bus.InProcessEventBus
import com.budgetbuddy.platform.bus.InProcessQueryBus
import com.budgetbuddy.platform.eventstore.InMemoryEventStore
import com.budgetbuddy.platform.security.Bcrypt
import com.budgetbuddy.platform.security.JwtTokens
import com.budgetbuddy.reporting.module.ReportingModule
import com.budgetbuddy.sharedkernel.application.CommandBus
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.QueryBus
// kordon:imports

/**
 * The application without its HTTP layer: creates the shared infrastructure, builds the module of
 * every bounded context and registers their handlers in the buses.
 */
class Backend(
    val config: AppConfig,
    val clock: Clock,
) {
    private val eventBus = InProcessEventBus()
    private val eventStore = InMemoryEventStore(eventBus)

    val commandBus: CommandBus = InProcessCommandBus()
    val queryBus: QueryBus = InProcessQueryBus()
    val tokens = JwtTokens(config.jwtSecret, clock)

    init {
        val modules =
            listOf<ContextModule>(
                IdentityModule(eventStore, InMemoryUserDirectory(), BcryptPasswordHasher(Bcrypt(config.bcryptCost))),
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
}
