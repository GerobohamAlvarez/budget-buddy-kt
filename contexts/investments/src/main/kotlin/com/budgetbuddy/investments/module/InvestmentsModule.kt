package com.budgetbuddy.investments.module

import java.time.Clock

import com.budgetbuddy.investments.application.handler.ChangeFundHandler
import com.budgetbuddy.investments.application.handler.CorrectOrderHandler
import com.budgetbuddy.investments.application.handler.CreateFundHandler
import com.budgetbuddy.investments.application.handler.DeleteOrderHandler
import com.budgetbuddy.investments.application.handler.DeletePriceHandler
import com.budgetbuddy.investments.application.handler.FundProjectionHandler
import com.budgetbuddy.investments.application.handler.GetDailyPortfolioHandler
import com.budgetbuddy.investments.application.handler.GetPortfolioHandler
import com.budgetbuddy.investments.application.handler.GetPortfolioHistoryHandler
import com.budgetbuddy.investments.application.handler.ListPricesHandler
import com.budgetbuddy.investments.application.handler.LoadPricesHandler
import com.budgetbuddy.investments.application.handler.PayingAccountProjectionHandler
import com.budgetbuddy.investments.application.handler.RecordOrderHandler
import com.budgetbuddy.investments.application.handler.ReviewPricesHandler
import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.infrastructure.persistence.EventSourcedFundRepository
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
import com.budgetbuddy.sharedkernel.infrastructure.EventStore
// kordon:imports

/**
 * Wiring of the investments context: its repositories and handlers, built with plain constructors.
 * `kordon add` inserts new lines above each `// kordon:` marker; keep the markers.
 */
class InvestmentsModule(
    eventStore: EventStore,
    clock: Clock,
    view: InvestmentsView,
) : ContextModule {
    private val funds = EventSourcedFundRepository(eventStore)
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            CreateFundHandler(funds, view),
            ChangeFundHandler(funds, view),
            RecordOrderHandler(funds, view, clock),
            CorrectOrderHandler(funds, view, clock),
            DeleteOrderHandler(funds, view),
            LoadPricesHandler(funds, clock),
            DeletePriceHandler(funds),
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            GetPortfolioHandler(view),
            ListPricesHandler(view),
            ReviewPricesHandler(view),
            GetPortfolioHistoryHandler(view, clock),
            GetDailyPortfolioHandler(view, clock),
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            FundProjectionHandler(view),
            PayingAccountProjectionHandler(view),
            // kordon:event-handlers
        )
}
