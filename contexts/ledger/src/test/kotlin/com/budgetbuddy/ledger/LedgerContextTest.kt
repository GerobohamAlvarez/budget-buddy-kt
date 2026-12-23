package com.budgetbuddy.ledger

import org.junit.jupiter.api.Test

import com.budgetbuddy.ledger.application.command.LedgerCommand
import com.budgetbuddy.ledger.application.query.LedgerQuery
import com.budgetbuddy.ledger.module.LedgerModule
import com.budgetbuddy.sharedkernel.testing.ContextTest

/**
 * Tests of the whole ledger context: the real module on in-memory infrastructure.
 * The inherited completeness test fails if a command or query has no handler in the module.
 */
class LedgerContextTest :
    ContextTest<LedgerModule>(
        commands = LedgerCommand::class,
        queries = LedgerQuery::class,
        module = { infra -> LedgerModule(infra.eventStore, infra.clock) },
    ) {
    @Test
    fun `runs a use case of the context`() =
        test {
            // TODO(kordon): dispatch the commands of a use case and check the result, for example:
            //   assertSuccess(dispatch(CreateOrderCommand(orderId)))
            //   assertPublished(OrderCreated(orderId))
        }
}
