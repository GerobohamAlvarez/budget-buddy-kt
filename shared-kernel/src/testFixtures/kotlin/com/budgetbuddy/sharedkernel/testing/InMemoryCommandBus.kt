package com.budgetbuddy.sharedkernel.testing

import kotlin.reflect.KClass

import com.budgetbuddy.sharedkernel.application.Command
import com.budgetbuddy.sharedkernel.application.CommandBus
import com.budgetbuddy.sharedkernel.application.CommandHandler
import com.budgetbuddy.sharedkernel.domain.Outcome

/** [CommandBus] in memory: one handler per command type; dispatching a command without handler fails. */
class InMemoryCommandBus : CommandBus {
    private val handlers = mutableMapOf<KClass<*>, CommandHandler<*, *>>()

    override fun register(handler: CommandHandler<*, *>) {
        require(
            handler.commandType !in handlers,
        ) { "A handler for ${handler.commandType.simpleName} is already registered" }
        handlers[handler.commandType] = handler
    }

    override suspend fun <E> dispatch(command: Command<E>): Outcome<E, Unit> {
        val handler = handlers[command::class] ?: error("No handler registered for ${command::class.simpleName}")
        @Suppress("UNCHECKED_CAST")
        return (handler as CommandHandler<Command<E>, E>).handle(command)
    }

    /** True if a handler is registered for [commandType]. */
    fun handles(commandType: KClass<*>): Boolean = commandType in handlers
}
