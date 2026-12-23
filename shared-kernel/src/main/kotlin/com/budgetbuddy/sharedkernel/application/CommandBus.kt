package com.budgetbuddy.sharedkernel.application

import com.budgetbuddy.sharedkernel.domain.Outcome

/**
 * Routes each command to the handler registered for its type. The implementation is yours:
 * in process, with transactions, retries or logging.
 */
interface CommandBus {
    fun register(handler: CommandHandler<*, *>)

    suspend fun <E> dispatch(command: Command<E>): Outcome<E, Unit>
}
