package com.budgetbuddy.app

import java.time.Clock

import com.budgetbuddy.app.mcp.McpCallLog
import com.budgetbuddy.app.mcp.McpProposals
import com.budgetbuddy.app.persistence.JdbcAccessTokenView
import com.budgetbuddy.app.persistence.JdbcBudgetView
import com.budgetbuddy.app.persistence.JdbcInvestmentsView
import com.budgetbuddy.app.persistence.JdbcLedgerView
import com.budgetbuddy.app.persistence.JdbcRecurrenceView
import com.budgetbuddy.app.persistence.JdbcReportView
import com.budgetbuddy.app.persistence.JdbcRuleView
import com.budgetbuddy.app.persistence.JdbcSavingsGoalView
import com.budgetbuddy.app.persistence.JdbcUserDirectory
import com.budgetbuddy.app.persistence.eventSerializer
import com.budgetbuddy.budgeting.module.BudgetingModule
import com.budgetbuddy.identity.application.command.RevokeAllAccessTokensCommand
import com.budgetbuddy.identity.application.query.UsersWithAccessTokensQuery
import com.budgetbuddy.identity.module.IdentityModule
import com.budgetbuddy.investments.module.InvestmentsModule
import com.budgetbuddy.ledger.application.command.GenerateDueOccurrencesCommand
import com.budgetbuddy.ledger.application.query.UsersWithDueOccurrencesQuery
import com.budgetbuddy.ledger.module.LedgerModule
import com.budgetbuddy.platform.bus.InProcessCommandBus
import com.budgetbuddy.platform.bus.InProcessEventBus
import com.budgetbuddy.platform.bus.InProcessQueryBus
import com.budgetbuddy.platform.bus.TransactionalCommandBus
import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.platform.eventstore.JdbcEventStore
import com.budgetbuddy.platform.job.DailyJob
import com.budgetbuddy.platform.projection.ProjectionRebuilder
import com.budgetbuddy.platform.security.Bcrypt
import com.budgetbuddy.platform.security.JwtTokens
import com.budgetbuddy.reporting.module.ReportingModule
import com.budgetbuddy.sharedkernel.application.CommandBus
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.Projection
import com.budgetbuddy.sharedkernel.application.QueryBus
import com.budgetbuddy.sharedkernel.domain.Outcome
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
            IdentityModule(
                eventStore,
                clock,
                JdbcUserDirectory(database),
                JdbcAccessTokenView(database),
                BcryptPasswordHasher(Bcrypt(config.bcryptCost)),
            ),
            LedgerModule(
                eventStore,
                clock,
                JdbcLedgerView(database),
                JdbcRecurrenceView(database),
                JdbcRuleView(database),
            ),
            BudgetingModule(eventStore, clock, JdbcBudgetView(database), JdbcSavingsGoalView(database)),
            ReportingModule(clock, JdbcReportView(database)),
            InvestmentsModule(eventStore, clock, JdbcInvestmentsView(database)),
            // kordon:modules
        )

    val commandBus: CommandBus = TransactionalCommandBus(InProcessCommandBus(), database)
    val queryBus: QueryBus = InProcessQueryBus()
    val tokens = JwtTokens(config.jwtSecret, clock)
    val mcpCalls = McpCallLog(database, clock)
    val mcpProposals = McpProposals(database, clock)

    /** Generates the due occurrences of the recurrences of every user. */
    val dailyJob = DailyJob("recurrences", clock) { generateDueOccurrences() }

    init {
        modules.forEach { module ->
            module.commandHandlers.forEach(commandBus::register)
            module.queryHandlers.forEach(queryBus::register)
            module.eventHandlers.forEach(eventBus::subscribe)
        }
    }

    suspend fun generateDueOccurrences() {
        queryBus.ask(UsersWithDueOccurrencesQuery).forEach { userId ->
            val outcome = commandBus.dispatch(GenerateDueOccurrencesCommand(userId))
            check(outcome is Outcome.Success) { "The occurrences of ${userId.value} failed: $outcome" }
        }
    }

    /** For data that come from a backup: a token that was revoked after it would work again. */
    suspend fun revokeAccessTokens() {
        queryBus.ask(UsersWithAccessTokensQuery).forEach { userId ->
            val outcome = commandBus.dispatch(RevokeAllAccessTokensCommand(userId))
            check(outcome is Outcome.Success) { "The tokens of ${userId.value} are not revoked: $outcome" }
        }
    }

    /** Rebuilds the read models that need it and returns their names. Call it before serving requests. */
    suspend fun start(): List<String> =
        ProjectionRebuilder(database, eventStore)
            .rebuild(modules.flatMap { it.eventHandlers }.filterIsInstance<Projection<*>>())
}
