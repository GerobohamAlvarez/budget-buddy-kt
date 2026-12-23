package com.budgetbuddy.identity

import org.junit.jupiter.api.Test

import com.budgetbuddy.identity.application.command.IdentityCommand
import com.budgetbuddy.identity.application.query.IdentityQuery
import com.budgetbuddy.identity.module.IdentityModule
import com.budgetbuddy.sharedkernel.testing.ContextTest

/**
 * Tests of the whole identity context: the real module on in-memory infrastructure.
 * The inherited completeness test fails if a command or query has no handler in the module.
 */
class IdentityContextTest :
    ContextTest<IdentityModule>(
        commands = IdentityCommand::class,
        queries = IdentityQuery::class,
        module = { infra -> IdentityModule(infra.eventStore, infra.clock) },
    ) {
    @Test
    fun `runs a use case of the context`() =
        test {
            // TODO(kordon): dispatch the commands of a use case and check the result, for example:
            //   assertSuccess(dispatch(CreateOrderCommand(orderId)))
            //   assertPublished(OrderCreated(orderId))
        }
}
