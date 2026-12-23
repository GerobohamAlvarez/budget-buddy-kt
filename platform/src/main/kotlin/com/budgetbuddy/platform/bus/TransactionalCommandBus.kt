package com.budgetbuddy.platform.bus

import com.budgetbuddy.platform.database.Database
import com.budgetbuddy.sharedkernel.application.Command
import com.budgetbuddy.sharedkernel.application.CommandBus
import com.budgetbuddy.sharedkernel.domain.Outcome

/** Runs each command of [bus] in one transaction: everything it saves, or nothing if it fails. */
class TransactionalCommandBus(
    private val bus: CommandBus,
    private val database: Database,
) : CommandBus by bus {
    override suspend fun <E> dispatch(command: Command<E>): Outcome<E, Unit> =
        try {
            database.transaction {
                val outcome = bus.dispatch(command)
                if (outcome is Outcome.Failure) throw Rejected(outcome)
                outcome
            }
        } catch (rejected: Rejected) {
            @Suppress("UNCHECKED_CAST")
            rejected.outcome as Outcome<E, Unit>
        }

    /** Leaves the transaction without saving; it never gets out of [dispatch]. */
    private class Rejected(
        val outcome: Outcome<*, *>,
    ) : RuntimeException(null, null, false, false)
}
