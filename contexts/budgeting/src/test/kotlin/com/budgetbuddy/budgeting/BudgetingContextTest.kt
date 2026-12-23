package com.budgetbuddy.budgeting

import org.junit.jupiter.api.Test

import com.budgetbuddy.budgeting.application.command.BudgetingCommand
import com.budgetbuddy.budgeting.application.query.BudgetingQuery
import com.budgetbuddy.budgeting.module.BudgetingModule
import com.budgetbuddy.sharedkernel.testing.ContextTest

/**
 * Tests of the whole budgeting context: the real module on in-memory infrastructure.
 * The inherited completeness test fails if a command or query has no handler in the module.
 */
class BudgetingContextTest :
    ContextTest<BudgetingModule>(
        commands = BudgetingCommand::class,
        queries = BudgetingQuery::class,
        module = { infra -> BudgetingModule(infra.eventStore, infra.clock) },
    ) {
    @Test
    fun `runs a use case of the context`() =
        test {
            // TODO(kordon): dispatch the commands of a use case and check the result, for example:
            //   assertSuccess(dispatch(CreateOrderCommand(orderId)))
            //   assertPublished(OrderCreated(orderId))
        }
}
