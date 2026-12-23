package com.budgetbuddy.app

import java.time.Clock

import com.budgetbuddy.app.persistence.JdbcLedgerView
import com.budgetbuddy.app.persistence.JdbcUserDirectory
import com.budgetbuddy.app.persistence.eventSerializer
import com.budgetbuddy.budgeting.module.BudgetingModule
import com.budgetbuddy.identity.module.IdentityModule
import com.budgetbuddy.ledger.module.LedgerModule
import com.budgetbuddy.platform.bus.InProcessCommandBus
import com.budgetbuddy.platform.bus.InProcessEventBus
import com.budgetbuddy.platform.bus.InProcessQueryBus
import com.budgetbuddy.platform.bus.TransactionalCommandBus
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.platform.eventstore.JdbcEventStore
import com.budgetbuddy.platform.projection.ProjectionRebuilder
import com.budgetbuddy.platform.security.Bcrypt
import com.budgetbuddy.platform.security.JwtTokens
import com.budgetbuddy.reporting.module.ReportingModule
import com.budgetbuddy.sharedkernel.application.CommandBus
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.application.QueryBus
// kordon:imports

/**
 * The application without its HTTP layer: creates the shared infrastructure, builds the module of
 * every bounded context and registers their handlers in the buses.
 */
class Backend(
    val config: AppConfig,
    private val database: Database,
    val clock: Clock,
) {
    private val eventBus = InProcessEventBus()
    private val eventStore = JdbcEventStore(database, eventSerializer(), eventBus, clock)
    private val modules =
        listOf<ContextModule>(
            IdentityModule(eventStore, JdbcUserDirectory(database), BcryptPasswordHasher(Bcrypt(config.bcryptCost))),
            LedgerModule(eventStore, clock, JdbcLedgerView(database)),
            BudgetingModule(eventStore, clock),
            ReportingModule(eventStore, clock),
            // kordon:modules
        )

    val commandBus: CommandBus = TransactionalCommandBus(InProcessCommandBus(), database)
    val queryBus: QueryBus = InProcessQueryBus()
    val tokens = JwtTokens(config.jwtSecret, clock)

    init {
        modules.forEach { module ->
            module.commandHandlers.forEach(commandBus::register)
            module.queryHandlers.forEach(queryBus::register)
            module.eventHandlers.forEach(eventBus::subscribe)
        }
    }

    /** Rebuilds the read models that need it and returns their names. Call it before serving requests. */
    suspend fun start(): List<String> =
        ProjectionRebuilder(database, eventStore)
            .rebuild(modules.flatMap { it.eventHandlers }.filterIsInstance<Projection<*>>())
}
