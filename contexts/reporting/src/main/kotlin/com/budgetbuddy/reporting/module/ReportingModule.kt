package com.budgetbuddy.reporting.module

import java.time.Clock

import com.budgetbuddy.reporting.application.handler.CompareMonthsHandler
import com.budgetbuddy.reporting.application.handler.GetEvolutionHandler
import com.budgetbuddy.reporting.application.handler.GetMoneyHabitsHandler
import com.budgetbuddy.reporting.application.handler.GetMonthlySummaryHandler
import com.budgetbuddy.reporting.application.handler.GetPeriodReportHandler
import com.budgetbuddy.reporting.application.handler.GetSpendingByCategoryHandler
import com.budgetbuddy.reporting.application.handler.GetYearEndForecastHandler
import com.budgetbuddy.reporting.application.handler.OpeningReportHandler
import com.budgetbuddy.reporting.application.handler.TransactionReportHandler
import com.budgetbuddy.reporting.application.port.ReportView
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.application.ContextModule
import com.budgetbuddy.sharedkernel.application.EventHandler
import com.budgetbuddy.sharedkernel.application.QueryHandler
// kordon:imports

/**
 * Wiring of the reporting context: its repositories and handlers, built with plain constructors.
 * `kordon add` inserts new lines above each `// kordon:` marker; keep the markers.
 */
class ReportingModule(
    clock: Clock,
    view: ReportView,
) : ContextModule {
    // kordon:repositories

    override val commandHandlers: List<CommandHandler<*, *>> =
        listOf(
            // kordon:command-handlers
        )
    override val queryHandlers: List<QueryHandler<*, *>> =
        listOf(
            GetMonthlySummaryHandler(view),
            GetSpendingByCategoryHandler(view),
            GetEvolutionHandler(view),
            GetYearEndForecastHandler(view, clock),
            CompareMonthsHandler(view),
            GetPeriodReportHandler(view, clock),
            GetMoneyHabitsHandler(view, clock),
            // kordon:query-handlers
        )
    override val eventHandlers: List<EventHandler<*>> =
        listOf(
            TransactionReportHandler(view),
            OpeningReportHandler(view),
            // kordon:event-handlers
        )
}
