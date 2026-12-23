package com.budgetbuddy.sharedkernel.application

import kotlin.reflect.KClass

import com.budgetbuddy.sharedkernel.domain.Outcome

/**
 * Handles one command type: loads the aggregate, calls its business method and saves it.
 *
 * Command handlers never call external systems (email, payments, APIs); those effects belong
 * in an [EventHandler] that reacts to the stored event.
 */
interface CommandHandler<C : Command<E>, E> {
    /** The command this handler handles; the [CommandBus] routes by it. */
    val commandType: KClass<C>

    /** Returns `Outcome.Success(Unit)` or the business error. Technical failures are thrown. */
    suspend fun handle(command: C): Outcome<E, Unit>
}
