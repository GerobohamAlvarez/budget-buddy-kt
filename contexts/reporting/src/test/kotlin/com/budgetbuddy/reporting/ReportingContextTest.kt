package com.budgetbuddy.reporting

import org.junit.jupiter.api.Test

import com.budgetbuddy.reporting.application.command.ReportingCommand
import com.budgetbuddy.reporting.application.query.ReportingQuery
import com.budgetbuddy.reporting.module.ReportingModule
import com.budgetbuddy.sharedkernel.testing.ContextTest

/**
 * Tests of the whole reporting context: the real module on in-memory infrastructure.
 * The inherited completeness test fails if a command or query has no handler in the module.
 */
class ReportingContextTest :
    ContextTest<ReportingModule>(
        commands = ReportingCommand::class,
        queries = ReportingQuery::class,
        module = { infra -> ReportingModule(infra.eventStore, infra.clock) },
    ) {
    @Test
    fun `runs a use case of the context`() =
        test {
            // TODO(kordon): dispatch the commands of a use case and check the result, for example:
            //   assertSuccess(dispatch(CreateOrderCommand(orderId)))
            //   assertPublished(OrderCreated(orderId))
        }
}
