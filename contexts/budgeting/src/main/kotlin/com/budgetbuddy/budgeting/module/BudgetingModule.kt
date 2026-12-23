package com.budgetbuddy.budgeting.module

import java.time.Clock

import com.budgetbuddy.budgeting.application.handler.BudgetCategoryProjectionHandler
import com.budgetbuddy.budgeting.application.handler.BudgetProjectionHandler
import com.budgetbuddy.budgeting.application.handler.DeletedCategoryHandler
import com.budgetbuddy.budgeting.application.handler.GetBudgetProgressHandler
import com.budgetbuddy.budgeting.application.handler.RemoveBudgetHandler
import com.budgetbuddy.budgeting.application.handler.SetBudgetHandler
import com.budgetbuddy.budgeting.application.handler.SpendingProjectionHandler
import com.budgetbuddy.budgeting.application.port.BudgetView
import com.budgetbuddy.budgeting.infrastructure.persistence.EventSourcedBudgetRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.infrastructure.EventStore
// kordon:imports

/**
 * Wiring of the budgeting context: its repositories and handlers, built with plain constructors.
 * `kordon add` inserts new lines above each `// kordon:` marker; keep the markers.
 */
class BudgetingModule(
    eventStore: EventStore,
    clock: Clock,
    view: BudgetView,
) : ContextModule {
    private val budgetRepository = EventSourcedBudgetRepository(eventStore)
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            SetBudgetHandler(budgetRepository, view, clock),
            RemoveBudgetHandler(budgetRepository, view, clock),
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            GetBudgetProgressHandler(view),
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            BudgetProjectionHandler(view),
            BudgetCategoryProjectionHandler(view),
            SpendingProjectionHandler(view),
            DeletedCategoryHandler(budgetRepository, clock),
            // kordon:event-handlers
        )
}
